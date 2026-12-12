package com.minefield.view;

import com.minefield.database.DatabaseArchive;
import com.minefield.database.DatabaseArchive.Snapshot;
import com.minefield.database.MySqlBackupArchive;
import com.minefield.service.AccountService;
import com.minefield.service.AdminService;
import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Chọn archive, hiển thị kết quả kiểm tra và yêu cầu xác nhận riêng trước khi restore. */
final class AdminBackupPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final JTextArea result=new JTextArea(8,72);
    private final Runnable restart;
    private Object selected;
    private final boolean mysql;
    private final JButton restore;

    AdminBackupPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied,Runnable restart){
        super(service,session,words,denied);
        this.restart=restart;
        mysql=service.mysqlRecoveryAvailable();
        var bar=row();
        bar.add(action("admin.action.DATABASE_BACKUP",this::backup));
        bar.add(action("admin.backupValidate",this::inspect));
        restore=action("admin.action.DATABASE_RESTORE",this::restore);
        restore.setEnabled(false);bar.add(restore);
        result.setEditable(false);result.setLineWrap(true);result.setWrapStyleWord(true);
        add(bar,BorderLayout.NORTH);add(new JScrollPane(result));
    }
    @Override void refresh(){
        if (mysql && selected == null)
            query(() -> io(() -> service.mysqlBackups().status(session)), state -> result.setText(
                    t("admin.recoveryActive") + " " + state.catalog() + " · " + state.generation()
                            + (state.event() == null ? "" : "\n" + state.event().id())));
    }

    private void backup(){
        Path dir=choose(true);
        if(dir==null)return;
        if(mysql)writeResult(()->io(()->service.mysqlBackups().backup(session,dir)),this::show);
        else writeResult(()->io(()->service.backups().backup(session,dir)),this::show);
    }
    private void inspect(){
        Path file=choose(false);
        if(file==null)return;
        selected=null;restore.setEnabled(false);result.setText("");
        if(mysql)query(()->io(()->service.mysqlBackups().inspect(session,file)),this::show);
        else query(()->io(()->service.backups().inspect(session,file)),this::show);
    }
    private void show(Object backup) {
        if (backup instanceof MySqlBackupArchive.Snapshot mysqlBackup) {
            var meta = mysqlBackup.manifest();
            selected = mysqlBackup;
            result.setText(mysqlBackup.path()+"\n"+t("admin.backupValid")+" "+meta.state()+"\n"
                    +t("analytics.timestamp")+"  "+DisplayFormat.timestamp(meta.time())+"\n"
                    +t("admin.backupSchema")+"  V"+meta.schemaVersion()+" · "+meta.source()+"\n"
                    +meta.rows().size()+" "+t("admin.backupTables")+" · "+mysqlBackup.archiveBytes()+" bytes\nSHA-256  "+meta.sha256());
            result.setCaretPosition(0);
            restore.setEnabled(true);
            return;
        }
        var snapshot = (Snapshot) backup;
        selected=snapshot;
        result.setText(snapshot.path()+"\n"+t("admin.backupValid")+"\n"
                +t("analytics.timestamp")+"  "+DisplayFormat.timestamp(snapshot.time().toString())+"\n"+t("admin.backupSchema")+"  V"+snapshot.schema()+"\n"
                +snapshot.bytes()+" bytes\nSHA-256  "+snapshot.sha256()+"\n"
                +t(snapshot.checksumVerified()?"admin.backupHashOK":"admin.backupNoHash"));
        result.setCaretPosition(0);
        restore.setEnabled(true);
    }
    private void restore(){
        var snapshot=selected;
        if(snapshot==null)return;
        Path path;
        String timestamp;
        int schema;
        if (snapshot instanceof MySqlBackupArchive.Snapshot file) {
            path=file.path(); timestamp=file.manifest().time(); schema=file.manifest().schemaVersion();
        } else {
            var file=(Snapshot)snapshot;
            path=file.path(); timestamp=file.time().toString(); schema=file.schema();
        }
        if(JOptionPane.showConfirmDialog(this,t("admin.restoreWarning")+"\n\n"+path.getFileName()
                +" · "+DisplayFormat.timestamp(timestamp)+" · V"+schema,t("admin.action.DATABASE_RESTORE"),
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.OK_OPTION)return;
        String why=confirm("admin.action.DATABASE_RESTORE",path.getFileName().toString());
        if(why==null)return;
        Callable<Path> operation;
        if (mysql) {
            var file = (MySqlBackupArchive.Snapshot) snapshot;
            operation=()->service.mysqlBackups().restore(session,file,why).protection().path();
        } else {
            var file = (Snapshot) snapshot;
            operation=()->service.backups().restore(session,file,why).path();
        }
        write(()->{
            Path protection=io(operation);
            SwingUtilities.invokeLater(()->{
                if(isDisplayable())dialog("admin.action.DATABASE_RESTORE",t("admin.restoreDone")+"\n"+protection);
                restart.run();
            });
            return null;
        },()->{});
    }
    private Path choose(boolean directory){
        var chooser=new JFileChooser();
        chooser.setDialogTitle(t(directory?"admin.backupFolder":mysql?"admin.mysqlBackupOpen":"admin.backupOpen"));
        if(directory)chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        else chooser.setFileFilter(mysql ? new FileNameExtensionFilter("MySQL", "mfmysql")
                : new FileNameExtensionFilter("SQLite","db","sqlite","sqlite3"));
        return chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION?chooser.getSelectedFile().toPath():null;
    }
    private <T> T io(Callable<T> task)throws Exception{
        try{return task.call();}
        catch(DatabaseArchive.Invalid invalid){
            throw new AccountService.Rejected(mysql?"admin.badMySqlBackup":"admin.badBackup");
        }
        catch(IOException failure){throw new AccountService.Rejected("admin.backupIO");}
    }
}
