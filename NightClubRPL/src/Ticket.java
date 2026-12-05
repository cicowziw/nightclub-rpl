// class model buat ngebungkus satu baris data tiket dari database
public class Ticket {

	// variabel private buat nyimpen data tiket (enkapsulasi oop)
	private int id;
	private String customerName;
	private String eventName;
	private String ticketType;
	private int price;

	// constructor buat ngisi semua data pas objek Ticket baru dibikin
	public Ticket(int id, String customerName, String eventName, String ticketType, int price) {
		// isi variabel id di class ini
		this.id = id;
		// isi variabel nama pengunjung
		this.customerName = customerName;
		// isi variabel nama event
		this.eventName = eventName;
		// isi variabel tipe tiket
		this.ticketType = ticketType;
		// isi variabel harga tiket
		this.price = price;
	}

	// getter buat ngambil angka id tiket
	public int getId() {
		return id;
	}

	// getter buat ngambil nama pengunjung
	public String getCustomerName() {
		return customerName;
	}

	// getter buat ngambil nama event
	public String getEventName() {
		return eventName;
	}

	// getter buat ngambil tipe tiket
	public String getTicketType() {
		return ticketType;
	}

	// getter buat ngambil harga tiket
	public int getPrice() {
		return price;
	}
}