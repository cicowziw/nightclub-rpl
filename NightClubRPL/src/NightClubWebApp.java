// import library server web bawaan java
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

// import library buat baca file, jaringan, dan database sql
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// class utama yang jadi server web sekaligus controller crud
public class NightClubWebApp {

	// method main titik awal aplikasi dijalankan
	public static void main(String[] args) throws Exception {
		// panggil fungsi buat nyiapin tabel database dulu
		KoneksiDB.initDatabase();

		// tentuin port server lokal di 8080
		int port = 8080;
		// bikin server http di port 8080
		HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

		// 1 buat nampilin halaman utama dan daftar ticket (READ)
		server.createContext("/", exchange -> {
			// tolak kalo request bukan metode GET
			if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
				sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
				return;
			}
			// baca kerangka tampilan dari file index.html
			String templateHtml = Files.readString(Path.of("index.html"), StandardCharsets.UTF_8);
			// ganti tulisan {{DATA_TIKET}} di html pake baris data asli dari database
			String htmlSiapTampil = templateHtml.replace("{{DATA_TIKET}}", buildTableRows());
			// kirim halaman html yang udah lengkap ke browser
			sendResponse(exchange, 200, "text/html; charset=UTF-8", htmlSiapTampil);
		});

		// rute khusus buat ngirim file style.css terpisah ke browser
		server.createContext("/style.css", exchange -> {
			// cek kalo file style.css ada, baca isinya
			String css = Files.exists(Path.of("style.css"))
					? Files.readString(Path.of("style.css"), StandardCharsets.UTF_8)
					: "";
			// kirim isi css ke browser
			sendResponse(exchange, 200, "text/css; charset=UTF-8", css);
		});

		// 2 buat nambah pesanan ticket baru (CREATE)
		server.createContext("/add", exchange -> {
			// pastiin data dikirim lewat form POST
			if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
				// baca semua teks kiriman dari form html
				String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
				// pecah data form jadi pasangan nama input sama isinya
				Map<String, String> params = parseFormData(body);

				// ambil nama pengunjung dari form (kalo kosong diisi Tamu)
				String customerName = params.getOrDefault("customerName", "Tamu");
				// ambil nama event yang dipilih
				String eventName = params.getOrDefault("eventName", "Friday Night Party");
				// ambil tipe tiket yang dipilih
				String ticketType = params.getOrDefault("ticketType", "Regular");
				// tentuin harga: kalo VIP 1 juta, kalo Regular 500 ribu
				int price = "VIP".equalsIgnoreCase(ticketType) ? 1000000 : 500000;

				// query sql buat masukin data tiket baru ke tabel
				String sql = "INSERT INTO tickets (customer_name, event_name, ticket_type, price) VALUES (?, ?, ?, ?)";
				// buka koneksi dan isi tanda tanya (?) pake data dari form
				try (Connection conn = KoneksiDB.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
					// isi tanda tanya ke-1 sama nama pengunjung
					ps.setString(1, customerName);
					// isi tanda tanya ke-2 sama nama event
					ps.setString(2, eventName);
					// isi tanda tanya ke-3 sama tipe tiket
					ps.setString(3, ticketType);
					// isi tanda tanya ke-4 sama harga tiket
					ps.setInt(4, price);
					// jalanin query simpan ke database
					ps.executeUpdate();
				} catch (SQLException e) {
					// tampilin error kalo gagal simpan
					e.printStackTrace();
				}
			}
			// balikin browser ke halaman utama "/"
			redirectHome(exchange);
		});

		// 3 buat ubah tipe ticket Regular jadi VIP atau sebaliknya (UPDATE)
		server.createContext("/toggle", exchange -> {
			// ambil teks parameter dari url (contoh: id=1)
			String query = exchange.getRequestURI().getQuery();
			// pastiin parameter url ada dan diawali "id="
			if (query != null && query.startsWith("id=")) {
				// ambil angka id setelah tanda sama dengan (=)
				int id = Integer.parseInt(query.split("=")[1]);
				// query sql buat nuker tipe tiket sama harganya otomatis berdasarkan id
				String sql = "UPDATE tickets SET " +
						"ticket_type = CASE WHEN ticket_type = 'Regular' THEN 'VIP' ELSE 'Regular' END, " +
						"price = CASE WHEN ticket_type = 'Regular' THEN 1000000 ELSE 500000 END " +
						"WHERE id = ?";
				// buka koneksi dan jalanin perintah update
				try (Connection conn = KoneksiDB.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
					// masukin id tiket yang mau diubah
					ps.setInt(1, id);
					// jalanin query update
					ps.executeUpdate();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			// balikin browser ke halaman utama "/"
			redirectHome(exchange);
		});

		// 4 buat hapus data ticket berdasarkan id (DELETE)
		server.createContext("/delete", exchange -> {
			// ambil teks parameter dari url (contoh: id=1)
			String query = exchange.getRequestURI().getQuery();
			// pastiin parameter url ada dan diawali "id="
			if (query != null && query.startsWith("id=")) {
				// ambil angka id tiket yang mau dihapus
				int id = Integer.parseInt(query.split("=")[1]);
				// query sql buat hapus 1 baris data berdasarkan id
				String sql = "DELETE FROM tickets WHERE id = ?";
				// buka koneksi dan jalanin perintah hapus
				try (Connection conn = KoneksiDB.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
					// masukin id tiket yang mau dihapus
					ps.setInt(1, id);
					// jalanin query delete
					ps.executeUpdate();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			// balikin browser ke halaman utama "/"
			redirectHome(exchange);
		});

		// pake pengaturan executor bawaan server
		server.setExecutor(null);
		// tampilin info di terminal kalo server udah jalan
		System.out.println("servernya aktif di port" + port);
		// nyalain server web
		server.start();
	}

	// fungsi buat ngambil semua data tiket dari tabel mysql
	private static List<Ticket> getAllTickets() {
		// siapin list kosong buat nampung objek tiket
		List<Ticket> list = new ArrayList<>();
		// ambil semua data diurutin dari id paling kecil (1, 2, 3...) ke bawah
		String sql = "SELECT * FROM tickets ORDER BY id ASC";
		// buka koneksi dan jalanin query select
		try (Connection conn = KoneksiDB.getConnection();
		     Statement stmt = conn.createStatement();
		     ResultSet rs = stmt.executeQuery(sql)) {
			// ulangi selama masih ada baris data di hasil query
			while (rs.next()) {
				// bungkus tiap baris data jadi objek Ticket lalu masukin ke list
				list.add(new Ticket(
						rs.getInt("id"),
						rs.getString("customer_name"),
						rs.getString("event_name"),
						rs.getString("ticket_type"),
						rs.getInt("price")
				));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		// balikin daftar semua tiket
		return list;
	}

	// fungsi buat ngerakit data list tiket jadi baris-baris tabel html (<tr>)
	private static String buildTableRows() {
		// ambil semua data tiket dari fungsi di atas
		List<Ticket> tickets = getAllTickets();
		// kalo tabel masih kosong, tampilin pesan belum ada data
		if (tickets.isEmpty()) {
			return "<tr><td colspan='6'>Belum ada data tiket.</td></tr>";
		}

		// siapin StringBuilder buat nyambung-nyambungin teks html
		StringBuilder rows = new StringBuilder();
		// ulangi buat setiap tiket yang ada di list
		for (Ticket t : tickets) {
			// kasih warna oranye kalo VIP, biru kalo Regular
			String badgeColor = "VIP".equalsIgnoreCase(t.getTicketType()) ? "#f59e0b" : "#3b82f6";
			// mulai baris tabel baru
			rows.append("<tr>")
					// kolom id pake angka aja tanpa tanda pagar (#)
					.append("<td>").append(t.getId()).append("</td>")
					// kolom nama pengunjung dibikin tebal
					.append("<td><strong>").append(escapeHtml(t.getCustomerName())).append("</strong></td>")
					// kolom nama event
					.append("<td>").append(escapeHtml(t.getEventName())).append("</td>")
					// kolom tipe tiket pake kotak warna
					.append("<td><span style='background:").append(badgeColor).append("; padding:2px 6px;'>")
					.append(t.getTicketType()).append("</span></td>")
					// kolom harga dikasih format titik/koma ribuan
					.append("<td>Rp ").append(String.format("%,d", t.getPrice())).append("</td>")
					// kolom tombol aksi buat ubah tipe sama hapus
					.append("<td>")
					.append("<a href='/toggle?id=").append(t.getId()).append("'>Ubah Tipe</a> ")
					.append("<a href='/delete?id=").append(t.getId()).append("' onclick='return confirm(\"Hapus tiket ini?\")'>Hapus</a>")
					.append("</td>")
					// tutup baris tabel
					.append("</tr>");
		}
		// balikin semua baris html yang udah jadi
		return rows.toString();
	}

	// fungsi buat mecah kiriman form web jadi Map (nama input -> isi input)
	private static Map<String, String> parseFormData(String body) {
		// siapin Map kosong
		Map<String, String> map = new HashMap<>();
		// pisahin tiap input berdasarkan tanda '&'
		for (String pair : body.split("&")) {
			// pisahin nama input sama isinya berdasarkan tanda '='
			String[] kv = pair.split("=", 2);
			if (kv.length == 2) {
				// ubah karakter kode url (kayak spasi) balik ke teks normal lalu simpan ke Map
				map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
						URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
			}
		}
		return map;
	}

	// fungsi keamanan biar karakter < > & dari input user ga ngerusak tampilan tabel
	private static String escapeHtml(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	// fungsi pembantu buat ngirim respon html/css ke browser
	private static void sendResponse(HttpExchange exchange, int status, String contentType, String response) throws IOException {
		// ubah teks respon jadi susunan byte UTF-8
		byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
		// kasih tau browser jenis konten yang dikirim (html atau css)
		exchange.getResponseHeaders().set("Content-Type", contentType);
		// kirim kode status http (misal 200) sama ukuran datanya
		exchange.sendResponseHeaders(status, bytes.length);
		// tulis datanya ke browser lalu tutup otomatis
		try (OutputStream os = exchange.getResponseBody()) {
			os.write(bytes);
		}
	}

	// fungsi pembantu buat ngarahin browser balik lagi ke halaman utama "/"
	private static void redirectHome(HttpExchange exchange) throws IOException {
		// set tujuan redirect ke "/"
		exchange.getResponseHeaders().set("Location", "/");
		// kirim kode status 302 (pindah halaman)
		exchange.sendResponseHeaders(302, -1);
		// tutup koneksi pertukaran http
		exchange.close();
	}
}