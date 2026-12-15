/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member A - platform, persistence, reports and application shell
 *
 * TODO(A): implement this file.
 * - main(String[]) starts Swing on the EDT
 * - build order: config -> adapter -> repositories -> id generator -> event bus ->
 * - subscribers -> validation chains -> services -> frames
 * - the only class that names concrete implementations
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
//what the hell are these comments khodary,
//at least tell the ai to write something understandable
package careflow.app;
import careflow.dashboard.DashboardService;
import careflow.persistence.*;
import careflow.platform.*;
import careflow.security.*;
import careflow.ui.*;
import javax.swing.*;
import java.nio.file.*;

public final class CareFlowApp{
    private CareFlowApp(){}
    public static void main(String[] args){SwingUtilities.invokeLater(CareFlowApp::start);}
    private static void start(){
        try{
            Path data=Path.of(System.getProperty("user.home"),".careflow");
            Files.createDirectories(data);
            Repository<User> users=RepositoryFactory.csvRepository(data.resolve("users.csv"),new UserCsvSerializer());
            PasswordHasher hasher=new PasswordHasher();seed(users,hasher);
            Session session=new Session();
            AuthService auth=new AuthService(users,hasher,session);
            DashboardService dash=new DashboardService(new EventBus());
            new LoginFrame(auth,u->new MainFrame(session,auth,dash).setVisible(true)).setVisible(true);
        }
        catch(Exception e){
            JOptionPane.showMessageDialog(null,"Startup failed: "+e.getMessage(),"CareFlow",JOptionPane.ERROR_MESSAGE);
        }
    }
    private static void seed(Repository<User> users,PasswordHasher hasher){
        if(!users.findAll().isEmpty())return;
        var hp=hasher.hash("Admin@123".toCharArray());
        users.save(new User("USR-1001","admin","System Administrator",hp.hash(),hp.salt(),Role.ADMINISTRATOR,RolePermissions.forRole(Role.ADMINISTRATOR),true));
        JOptionPane.showMessageDialog(null,"Demo administrator created\nUsername: admin\nPassword: Admin@123\nChange this temporary password before deployment.");
    }
}