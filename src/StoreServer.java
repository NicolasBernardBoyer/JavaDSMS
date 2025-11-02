import StoreModule.*;
import org.omg.CORBA.*;
import org.omg.CORBA.Object;
import org.omg.CosNaming.*;
import java.util.Scanner;

public class StoreServer  {
    public static void main(String[] args) {
        try {
            // initialize ORB
            ORB orb = ORB.init(args, null);

            // get reference to RootPOA and activate POA manager
            org.omg.CORBA.Object poaObj = orb.resolve_initial_references("RootPOA");
            org.omg.PortableServer.POA rootPoa = org.omg.PortableServer.POAHelper.narrow(poaObj);
            rootPoa.the_POAManager().activate();

            // create servant
            StoreImpl servant = new StoreImpl(); // implement this class
            org.omg.CORBA.Object ref = rootPoa.servant_to_reference(servant);
            StoreModule.Store href = StoreHelper.narrow(ref);

            // Bind object in naming service
            org.omg.CORBA.Object nameServiceObj = orb.resolve_initial_references("NameService");
            NamingContextExt nameService = NamingContextExtHelper.narrow(nameServiceObj);

            System.out.println("Enter the prefix of the store (QC, ON, BC)");

            // Have the user set the server's prefix
            Scanner sc = new Scanner(System.in);
            String prefix = sc.nextLine().trim().toUpperCase();

            servant.setPrefix(prefix);
            servant.startUdpListener();

            NameComponent[] name = nameService.to_name(prefix + "Store");
            nameService.rebind(name, href);

            System.out.println("Store CORBA server bound as " + prefix + "Store");

            // wait for requests
            orb.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
