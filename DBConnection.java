import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Single place to configure the database connection.
 *
 * Defaults can be overridden WITHOUT editing code by setting environment variables:
 *   HOTEL_DB_URL, HOTEL_DB_USER, HOTEL_DB_PASSWORD
 * e.g. (Linux/Mac)  export HOTEL_DB_PASSWORD=secret
 *      (Windows)    set HOTEL_DB_PASSWORD=secret
 */
public class DBConnection {
    private static final String URL = env("HOTEL_DB_URL",
            "jdbc:mysql://localhost:3306/hotel_db"
          + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USER     = env("HOTEL_DB_USER", "root");
    private static final String PASSWORD = env("HOTEL_DB_PASSWORD", "#Rishi2007");

    /** Set only when the driver jar had to be loaded from the project folder (no -cp given). */
    private static java.sql.Driver fallbackDriver;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");        // jar is on the classpath
        } catch (ClassNotFoundException e) {
            fallbackDriver = loadDriverFromFolder();           // e.g. plain "java Main" in VS Code
        }
        DriverManager.setLoginTimeout(10);   // seconds, so a wrong host doesn't hang forever
    }

    /** Looks for mysql-connector-j*.jar next to the program / in the working folder and loads it. */
    private static java.sql.Driver loadDriverFromFolder() {
        java.util.List<java.io.File> dirs = new java.util.ArrayList<>();
        dirs.add(new java.io.File(System.getProperty("user.dir")));
        try {
            dirs.add(new java.io.File(DBConnection.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()));
        } catch (Exception ignored) { }
        for (java.io.File dir : dirs) {
            java.io.File[] jars = dir.listFiles((d, n) -> n.startsWith("mysql-connector-j") && n.endsWith(".jar"));
            if (jars == null || jars.length == 0) continue;
            try {
                java.net.URLClassLoader cl = new java.net.URLClassLoader(
                        new java.net.URL[]{ jars[0].toURI().toURL() }, DBConnection.class.getClassLoader());
                return (java.sql.Driver) Class.forName("com.mysql.cj.jdbc.Driver", true, cl)
                        .getDeclaredConstructor().newInstance();
            } catch (Exception ignored) { }
        }
        throw new IllegalStateException(
            "MySQL JDBC driver not found. Keep mysql-connector-j-*.jar in the same folder as the .java files,\n"
          + "or run with:  java -cp \".:mysql-connector-j-26.10.0.jar\" Main   (Windows: use ; instead of :)");
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return (v == null || v.isEmpty()) ? fallback : v;
    }

    public static Connection getConnection() throws SQLException {
        if (fallbackDriver != null) {
            java.util.Properties p = new java.util.Properties();
            p.setProperty("user", USER);
            p.setProperty("password", PASSWORD);
            Connection c = fallbackDriver.connect(URL, p);
            if (c == null) throw new SQLException("Driver rejected URL: " + URL);
            return c;
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Quick startup check; returns null if OK, otherwise a human-readable problem. */
    public static String testConnection() {
        try (Connection c = getConnection()) {
            return null;
        } catch (SQLException e) {
            String hint;
            switch (e.getErrorCode()) {
                case 1045 -> hint = "Wrong MySQL username/password (set HOTEL_DB_PASSWORD or edit DBConnection.java).";
                case 1049 -> hint = "Database 'hotel_db' doesn't exist. Run: mysql -u root -p < schema.sql";
                default   -> hint = "Is MySQL running on localhost:3306?";
            }
            return e.getMessage() + "\n  -> " + hint;
        }
    }
}
