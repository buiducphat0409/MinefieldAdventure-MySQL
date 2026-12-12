package com.minefield.dao;

import com.minefield.adventure.AdventureEngine.ItemRequest;
import com.minefield.adventure.AdventureEngine.ItemEffect;
import com.minefield.adventure.AdventureEngine.Turn;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static com.minefield.dao.GameDao.query;
import static com.minefield.dao.GameDao.update;

/** Truy vấn tài chính theo chủ. Các thao tác ghi dùng Connection đang giữ khóa ghi của Service. */
public final class EconomyDao {
    private EconomyDao() {}
    public static final int DAILY_AUTO_COST = 100;
    private static final String DAILY_AUTO_FEE = "daily-auto-fee:100:";

    public static boolean dailyAutoPaid(Connection c,long owner,String session) throws SQLException {
        try (var q=query(c,"SELECT 1 FROM reward_claims WHERE user_id=? AND event_key=?",owner,DAILY_AUTO_FEE+session);
                var rows=q.executeQuery()) {
            return rows.next();
        }
    }

    /** Biên nhận mở Solver có khóa theo ván. Bên gọi giữ khóa chủ tài khoản. */
    public static boolean chargeDailyAuto(Connection c,long owner,String session) throws SQLException {
        if (dailyAutoPaid(c,owner,session)) return true;
        if (!debit(c,owner,DAILY_AUTO_COST)) return false;
        update(c,"INSERT INTO reward_claims(user_id,event_key,gold,xp) VALUES(?,?,0,0)",owner,DAILY_AUTO_FEE+session);
        return true;
    }

    static String dailyAutoSpending() {
        return "CASE WHEN event_key LIKE '"+DAILY_AUTO_FEE+"%' THEN "+DAILY_AUTO_COST+" ELSE 0 END";
    }

    public static boolean dailyAutoFee(String event) { return event.startsWith(DAILY_AUTO_FEE); }

    public enum Kind { CONSUMABLE, OUTFIT, THEME }

    public record Item(String code, String name, Kind kind, String effectJson, Long price, boolean active, long owned,
            boolean equipped, String nameVi, String nameEn, String descriptionVi, String descriptionEn) {
        public String localizedName(java.util.ResourceBundle words) {
            var edited=words.getLocale().getLanguage().equals("en")?nameEn:nameVi;
            String key="shop.name."+code;
            return edited!=null?edited:words.containsKey(key)?words.getString(key):name;
        }
        public String localizedDescription(java.util.ResourceBundle words) {
            var edited=words.getLocale().getLanguage().equals("en")?descriptionEn:descriptionVi;
            String key="shop.desc."+code;
            String text=edited!=null?edited:words.containsKey(key)?words.getString(key):name;
            var item=com.minefield.adventure.AdventureEngine.Item.byCode(code).orElse(null);
            if (item==null) return text;
            try {
                return text+" · "+words.getString("admin.effect."+item.name())+" "+decodeEffect(item,effectJson).amount();
            } catch (SQLException invalid) {
                return text;
            }
        }
    }

    public record Purchase(UUID id, String code, int quantity, long unitPrice) {
        public long cost() { return Math.multiplyExact(unitPrice, quantity); }
    }

    public record Entry(boolean reward, String id, String itemName, String code, long quantity, long goldDelta,
            String createdAt) {}

    public static long balance(Connection c, long owner) throws SQLException {
        try (var q = query(c, "SELECT gold FROM user_profiles WHERE user_id=?", owner); var row = q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing profile");
            return row.getLong(1);
        }
    }

    public static List<Item> items(Connection c, long owner) throws SQLException {
        var items = new ArrayList<Item>();
        try (var q = query(c, """
                SELECT i.code,i.name,i.kind,i.effect_json,s.price,coalesce(s.active,0),coalesce(p.quantity,0),coalesce(p.equipped_slot=i.kind,0),
                    i.name_vi,i.name_en,i.description_vi,i.description_en
                FROM items i LEFT JOIN shop_items s ON s.item_code=i.code
                LEFT JOIN user_inventory p ON p.item_code=i.code AND p.user_id=?
                WHERE s.active=1 OR p.quantity>0 ORDER BY i.kind,i.code
                """, owner); var row = q.executeQuery()) {
            while (row.next()) items.add(new Item(row.getString(1), row.getString(2), Kind.valueOf(row.getString(3)),
                    row.getString(4), row.getObject(5)==null?null:row.getLong(5), row.getBoolean(6), row.getLong(7), row.getBoolean(8),
                    row.getString(9),row.getString(10),row.getString(11),row.getString(12)));
        }
        return List.copyOf(items);
    }

    /** Mỗi tài khoản có một vị trí trang bị cho từng loại. Bên gọi giữ khóa ghi. */
    public static void equipment(Connection c,long owner,Item item,boolean equip) throws SQLException {
        if (equip) {
            update(c,"UPDATE user_inventory SET equipped_slot=NULL WHERE user_id=? AND equipped_slot=?",
                    owner,item.kind().name());
        }
        if (update(c,"UPDATE user_inventory SET equipped_slot=? WHERE user_id=? AND item_code=? AND quantity>0",
                equip?item.kind().name():null,owner,item.code())!=1)
            throw new SQLException("Missing owned cosmetic");
    }

    public static Purchase previous(Connection c, long owner, UUID id) throws SQLException {
        try (var q = query(c, "SELECT item_code,quantity,unit_price FROM transactions WHERE id=? AND user_id=?",
                id.toString(), owner); var row = q.executeQuery()) {
            return row.next()?new Purchase(id,row.getString(1),row.getInt(2),row.getLong(3)):null;
        }
    }

    public static boolean debit(Connection c, long owner, long cost) throws SQLException {
        return update(c, "UPDATE user_profiles SET gold=gold-? WHERE user_id=? AND gold>=?", cost, owner, cost)==1;
    }

    /** Chốt giá và tình trạng bán trước khi đọc báo giá trong giao dịch mua. */
    public static void lockCatalogItem(Connection c, String code) throws SQLException {
        if (!GameDao.isMySql(c)) return;
        try (var q = query(c, "SELECT item_code FROM shop_items WHERE item_code=? FOR SHARE", code);
             var rows = q.executeQuery()) {
            rows.next();
        }
    }

    public static ItemEffect itemEffect(Connection c,
            com.minefield.adventure.AdventureEngine.Item item) throws SQLException {
        try (var q=query(c,"SELECT effect_json FROM items WHERE code=? AND kind='CONSUMABLE'",item.code());
                var row=q.executeQuery()) {
            if (!row.next()) throw new SQLException("Missing Adventure item configuration","22000");
            return decodeEffect(item,row.getString(1));
        }
    }

    static ItemEffect decodeEffect(
            com.minefield.adventure.AdventureEngine.Item item,String json) throws SQLException {
        try {
            var object=GameDao.JSON.fromJson(json,com.google.gson.JsonObject.class);
            if (!item.name().equals(object.get("effect").getAsString())) throw new IllegalArgumentException();
            boolean versioned=object.has("revision");
            if (object.size()!=(versioned?3:2) || !object.getAsJsonPrimitive(item.parameter()).isNumber()
                    || versioned && !object.getAsJsonPrimitive("revision").isNumber()) throw new IllegalArgumentException();
            long revision=versioned?object.get("revision").getAsBigDecimal().longValueExact():1;
            var effect=new ItemEffect(revision,
                    object.get(item.parameter()).getAsBigDecimal().intValueExact());
            effect.validate(item);
            return effect;
        } catch (RuntimeException invalid) {
            throw new SQLException("Invalid Adventure item configuration","22000",invalid);
        }
    }

    public static boolean recordPurchase(Connection c, long owner, Purchase sale) throws SQLException {
        if (GameDao.isMySql(c)) {
            if (quantity(c, owner, sale.code()) > Long.MAX_VALUE - sale.quantity())
                throw new SQLException("Inventory quantity overflow");
            update(c, """
                    INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(?,?,?) AS incoming
                    ON DUPLICATE KEY UPDATE quantity=user_inventory.quantity+incoming.quantity
                    """, owner, sale.code(), sale.quantity());
            return insertOnce(c, "INSERT INTO transactions(id,user_id,item_code,quantity,unit_price) VALUES(?,?,?,?,?)",
                    sale.id().toString(), owner, sale.code(), sale.quantity(), sale.unitPrice());
        }
        if (update(c, """
                INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(?,?,?)
                ON CONFLICT(user_id,item_code) DO UPDATE SET quantity=quantity+excluded.quantity
                WHERE quantity<=?
                """, owner, sale.code(), sale.quantity(), Long.MAX_VALUE-sale.quantity())!=1)
            throw new SQLException("Inventory quantity overflow");
        return update(c, """
                INSERT INTO transactions(id,user_id,item_code,quantity,unit_price) VALUES(?,?,?,?,?)
                ON CONFLICT(id) DO NOTHING
                """, sale.id().toString(), owner, sale.code(), sale.quantity(), sale.unitPrice())==1;
    }

    public record ItemUsage(ItemRequest request, Turn turn) {}

    public static long quantity(Connection c, long owner, String code) throws SQLException {
        try (var q = query(c, "SELECT quantity FROM user_inventory WHERE user_id=? AND item_code=?", owner, code);
                var row = q.executeQuery()) {
            return row.next() ? row.getLong(1) : 0;
        }
    }

    /** Bên gọi giữ khóa owner và kiểm tra số lượng theo loại vật phẩm. */
    public static void setQuantity(Connection c,long owner,String code,long quantity) throws SQLException {
        String upsert = GameDao.isMySql(c) ? """
                INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(?,?,?) AS incoming
                ON DUPLICATE KEY UPDATE equipped_slot=IF(incoming.quantity=0,NULL,equipped_slot),
                    quantity=incoming.quantity
                """ : """
                INSERT INTO user_inventory(user_id,item_code,quantity) VALUES(?,?,?)
                ON CONFLICT(user_id,item_code) DO UPDATE SET
                    equipped_slot=CASE WHEN excluded.quantity=0 THEN NULL ELSE equipped_slot END,
                    quantity=excluded.quantity
                """;
        update(c,upsert,owner,code,quantity);
    }

    public static boolean consumeOne(Connection c, long owner, String code) throws SQLException {
        return update(c, """
                UPDATE user_inventory SET quantity=quantity-1
                WHERE user_id=? AND item_code=? AND quantity>0
                """, owner, code) == 1;
    }

    public static ItemUsage itemUsage(Connection c, long owner, String session, UUID event) throws SQLException {
        try (var q = query(c, "SELECT effect_json FROM item_usage_logs WHERE id=? AND user_id=? AND session_id=?",
                event.toString(), owner, session); var row = q.executeQuery()) {
            return row.next() ? GameDao.JSON.fromJson(row.getString(1), ItemUsage.class) : null;
        }
    }

    public static boolean recordUsage(Connection c, long owner, String session, String code, ItemUsage usage)
            throws SQLException {
        String insert = "INSERT INTO item_usage_logs(id,user_id,session_id,item_code,effect_json) VALUES(?,?,?,?,?)";
        return insertOnce(c, GameDao.isMySql(c) ? insert : insert + " ON CONFLICT(id) DO NOTHING",
                usage.request().eventId().toString(), owner, session, code, GameDao.JSON.toJson(usage));
    }

    /** Chỉ ghi Gold cho sự kiện mới. Lỗi số dư làm rollback cả dấu đã nhận. */
    public static void grant(Connection c, long owner, String event, long gold) throws SQLException {
        grant(c, owner, event, gold, 0);
    }

    /** Ghi biên nhận duy nhất, rồi cập nhật đồng thời hai số dư dưới khóa ghi. */
    public static boolean grant(Connection c, long owner, String event, long gold, long xp) throws SQLException {
        if (gold < 0 || xp < 0 || (gold == 0 && xp == 0))
            throw new IllegalArgumentException("Invalid reward amounts");
        String insert = "INSERT INTO reward_claims(user_id,event_key,gold,xp) VALUES(?,?,?,?)";
        if (!insertOnce(c, GameDao.isMySql(c) ? insert : insert + " ON CONFLICT(user_id,event_key) DO NOTHING",
                owner, event, gold, xp)) return false;
        if (update(c, "UPDATE user_profiles SET gold=gold+?,xp=xp+? WHERE user_id=? AND gold<=? AND xp<=?",
                gold, xp, owner, Long.MAX_VALUE-gold, Long.MAX_VALUE-xp)!=1)
            throw new SQLException("Reward balance overflow");
        return true;
    }

    private static boolean insertOnce(Connection c, String sql, Object... values) throws SQLException {
        try {
            return update(c, sql, values) == 1;
        } catch (SQLException failure) {
            if (failure.getErrorCode() == 1062 && GameDao.isMySql(c)) return false;
            throw failure;
        }
    }

    public static boolean eligibleVictory(Connection c, long owner, String session)
            throws SQLException {
        return eligibleVictory(c, owner, session, false);
    }

    public static boolean eligibleVictory(Connection c, long owner, String session,
                                          boolean allowHalfReward) throws SQLException {
        try (var q = query(c, """
                SELECT 1 FROM game_sessions
                WHERE id=? AND user_id=? AND gold_eligible=1 AND status='WON'
                  AND (campaign_edition=1
                       OR (rank_eligible=1 AND (mode<>'DAILY' OR official_attempt=1))
                       OR (?=1 AND rank_eligible=0 AND (
                           (mode IN ('CLASSIC','NO_GUESS') AND rank_reason='HELP')
                           OR (mode IN ('CUSTOM','TRAINING') AND rank_reason='PRACTICE')
                           OR (mode='DAILY' AND (
                               (official_attempt=1 AND rank_reason='HELP')
                               OR (official_attempt=0 AND rank_reason='DAILY_PRACTICE'))))))
                """, session, owner, allowHalfReward ? 1 : 0);
             var row = q.executeQuery()) {
            return row.next();
        }
    }

    public static List<Entry> history(Connection c, long owner, int limit, long offset) throws SQLException {
        var entries = new ArrayList<Entry>();
        try (var q = query(c, """
                SELECT reward,event_id,name,code,quantity,delta,stamp FROM (
                    SELECT 0 AS reward,t.id AS event_id,i.name,t.item_code AS code,t.quantity,
                        -t.quantity*t.unit_price AS delta,t.created_at AS stamp
                        FROM transactions t JOIN items i ON i.code=t.item_code WHERE t.user_id=?
                    UNION ALL
                    SELECT 1,event_key,NULL,NULL,0,gold-(%s),created_at FROM reward_claims
                    WHERE user_id=? AND (gold>0 OR (%s)>0)
                ) AS ledger ORDER BY stamp DESC,reward,event_id LIMIT ? OFFSET ?
                """.formatted(dailyAutoSpending(),dailyAutoSpending()), owner, owner, limit, offset); var row = q.executeQuery()) {
            while (row.next()) entries.add(new Entry(row.getBoolean(1),row.getString(2),row.getString(3),row.getString(4),
                    row.getLong(5),row.getLong(6),row.getString(7)));
        }
        return List.copyOf(entries);
    }
}
