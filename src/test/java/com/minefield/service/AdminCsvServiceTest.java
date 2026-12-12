package com.minefield.service;

import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.service.Admin.*;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.model.AdminHistory.*;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AdminCsvServiceTest {
    @TempDir Path temp;

    @Test void escapesVietnameseQuotesLineBreaksNullAndFormulaCells()throws Exception{
        var buffer=new StringWriter();
        AdminCsvService.line(buffer,"Mỏ, \"đỏ\"","dòng\nsau",null,"   =2+5","\t+4",-23,"＠sum");
        assertEquals("\"Mỏ, \"\"đỏ\"\"\",\"dòng\nsau\",,'   =2+5,'\t+4,-23,'＠sum\r\n",buffer.toString());
    }

    @Test void exportUsesSameFilterAndPaginationKeepsNoCredentialsAndAuditsSuccess()throws Exception {
        var db=new Database(temp.resolve("csv.db"));db.initialize();
        var accounts=new AccountService(db);
        var password="csv-sample-password".toCharArray();
        AccountFixtures.admin(db, "Operator", password);
        accounts.create("Explorer",password,false);
        accounts.create("Unmatched",password,false);
        var admin=accounts.login("Operator",password);
        var player=accounts.login("Explorer",password);
        accounts.update(player,"=Mỏ \"Đỏ\"", "default");
        try(var c=db.open()){
            for(int k=0;k<25;k++)GameDao.update(c,"""
                    INSERT INTO transactions(id,user_id,item_code,quantity,unit_price,created_at) VALUES(?,2,'shield',2,7,'2026-11-26 05:00:00')
                    ""","entry-"+String.format("%02d",k));
            GameDao.update(c,"INSERT INTO transactions(id,user_id,item_code,quantity,unit_price,created_at) "
                    +"VALUES('ignored',3,'shield',1,8,'2026-11-26 05:00:00')");
        }
        var service=accounts.admin();
        var date=LocalDate.parse("2026-11-26");
        var filter=new HistoryFilter(History.TRANSACTIONS,"Explorer","PURCHASE","shield",date,date,true,1);
        assertEquals(5,service.data().history(admin,filter).rows().size());
        assertEquals(-14L,service.data().history(admin,filter).rows().get(0).gold());
        var page=temp.resolve("page.csv");
        assertEquals(5,service.csv().export(admin,Report.HISTORY,filter,1,false,page));
        assertEquals(25,service.csv().export(admin,Report.HISTORY,filter,1,true,temp.resolve("filtered.csv")));
        assertTrue(Files.readString(page).startsWith("\uFEFFid,username,"));
        assertTrue(Files.readString(page).contains("entry-20"));
        assertFalse(Files.readString(page).contains("entry-00"));
        assertFalse(Files.readString(temp.resolve("filtered.csv")).contains("ignored"));
        var users=temp.resolve("players.csv");
        var scope=new UserFilter("Explorer",AccountState.ALL,null,UserSort.LOGIN,0);
        assertEquals(1,service.csv().export(admin,Report.USERS,scope,0,true,users));
        String csv=Files.readString(users);
        assertTrue(csv.contains("'=Mỏ"));
        assertFalse(csv.toLowerCase().contains("password"));
        assertFalse(csv.contains("Operator"));
        assertThrows(AccountService.Rejected.class,()->service.csv().export(player,Report.USERS,scope,0,true,temp.resolve("denied.csv")));
        assertThrows(java.io.IOException.class,()->service.csv().export(admin,Report.USERS,scope,0,true,page));
        assertThrows(java.io.IOException.class,()->service.csv().export(admin,Report.USERS,scope,0,true,temp.resolve("missing/users.csv")));
        assertEquals(3,service.logs(admin,new AuditFilter("",null,Action.CSV_EXPORT,Range.all(),0)).rows().size());
        try(var c=db.open()){
            GameDao.update(c,"CREATE TRIGGER refuse_csv_audit BEFORE INSERT ON admin_logs WHEN NEW.action='CSV_EXPORT' "
                +"BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        Path failed=temp.resolve("failed.csv");
        assertThrows(SQLException.class,()->service.csv().export(admin,Report.USERS,scope,0,true,failed));
        assertFalse(Files.exists(failed));
    }
}
