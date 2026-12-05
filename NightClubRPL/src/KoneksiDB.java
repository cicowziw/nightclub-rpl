// import library java buat koneksi ke database mysql
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// class buat ngatur koneksi ke mysql xampp
public class KoneksiDB {

	// alamat database lokal xampp port 3307 nama db nya db_nightclub
	private static final String URL = "jdbc:mysql://localhost:3307/db_nightclub";
	// user bawaan xampp
	private static final String USER = "root";
	// password xampp kosong
	private static final String PASS = "";

	// fungsi buat manggil koneksi db
	public static Connection getConnection() throws SQLException {
		// buka koneksi pake url, user, sama pass di atas
		return DriverManager.getConnection(URL, USER, PASS);
	}

	// fungsi buat bikin tabel otomatis pas aplikasi baru jalan
	public static void initDatabase() {
		// query sql buat bikin tabel tickets kalo belum ada
		String createTableSQL = "CREATE TABLE IF NOT EXISTS tickets ("
				// kolom id otomatis nambah angkanya (primary key)
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				// kolom nama pengunjung wajib diisi
				+ "customer_name VARCHAR(100) NOT NULL, "
				// kolom nama event wajib diisi
				+ "event_name VARCHAR(100) NOT NULL, "
				// kolom tipe tiket (Regular atau VIP)
				+ "ticket_type VARCHAR(20) NOT NULL, "
				// kolom harga tiket pake angka bulat
				+ "price INT NOT NULL"
				+ ")";

		// buka koneksi dan siapin statement buat jalanin sql
		try (Connection conn = getConnection();
		     Statement stmt = conn.createStatement()) {

			// jalanin query bikin tabel
			stmt.execute(createTableSQL);

			// cek dulu ada berapa data di tabel tickets
			ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM tickets");

			// kalo datanya masih 0 (kosong), masukin 2 data contoh awal
			if (rs.next() && rs.getInt(1) == 0) {
				stmt.executeUpdate("INSERT INTO tickets (customer_name, event_name, ticket_type, price) VALUES "
						// data pertama buat vhinchencia
						+ "('vhinchencia', 'Friday Night Party', 'Regular', 500000), "
						// data kedua buat christy
						+ "('christy', 'Saturday Live Music Night', 'VIP', 1000000)");
			}

			// tampilin pesan di terminal kalo db berhasil nyambung
			System.out.println("okey db udh terhuubng!");

			// tangkap error kalo mysql xampp belum dinyalain atau salah setting
		} catch (SQLException e) {
			System.err.println("gagal koneksiny ke mysql: " + e.getMessage());
		}
	}
}