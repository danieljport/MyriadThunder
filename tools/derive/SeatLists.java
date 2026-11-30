import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;

/**
 * The seat lists as the mod's own classes hold them, as JSON, for trees_pack.py (D-H13): estates from
 * EstateSeats.ORDER, town and city seats from Families.SEATS (with the town each names). Run against the built classes:
 * java -cp build/classes/java/main:<gson jar> tools/derive/SeatLists.java > tools/derive/families-trees/seats.json
 */
public class SeatLists {
	public static void main(String[] args) {
		StringBuilder b = new StringBuilder("{\"estate\": [");
		String sep = "";
		for (String id : EstateSeats.ORDER) { b.append(sep).append('"').append(id).append('"'); sep = ", "; }
		b.append("],\n \"town\": {");
		sep = "";
		for (var e : Families.SEATS.entrySet()) { b.append(sep).append('"').append(e.getKey()).append("\": \"").append(e.getValue()).append('"'); sep = ", "; }
		b.append("}}");
		System.out.println(b);
	}
}
