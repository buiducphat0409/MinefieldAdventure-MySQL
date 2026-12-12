package com.minefield.service;

import com.minefield.dao.AdminHistoryDao;
import com.minefield.model.AdminHistory.Event;
import com.minefield.model.AdminHistory.HistoryFilter;
import com.minefield.service.Analytics.Page;
import java.sql.SQLException;

/** Lịch sử toàn hệ thống. Không có điểm vào thay đổi hoặc phát lại tác dụng của bản ghi. */
public final class DataAdminService {
    private final AccountService accounts;

    DataAdminService(AccountService accounts){this.accounts=accounts;}

    public Page<Event> history(AccountService.Session session,HistoryFilter filter)throws SQLException {
        int size=AdminService.PAGE_SIZE;
        return accounts.adminTransaction(session,false,(c,a)->Page.of(AdminHistoryDao.list(c,filter,size+1,
                        (long)filter.page()*size),size));
    }
}
