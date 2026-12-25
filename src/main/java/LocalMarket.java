import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.Context;
import java.io.File;

public class LocalMarket {
    public static void main(String[] args) throws Exception {
        Tomcat server = new Tomcat();
        server.setBaseDir(new File("target/local").getAbsolutePath());
        server.setPort(args.length == 0 ? 8082 : Integer.parseInt(args[0]));
        server.getConnector().setProperty("address", "127.0.0.1");
        Context context = server.addWebapp("/ssm_zxncpshop", new File("src/main/webapp").getAbsolutePath());
        context.setParentClassLoader(LocalMarket.class.getClassLoader());
        server.start();
        server.getServer().await();
    }
}
