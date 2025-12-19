package dacd.cabeza;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;

public class SimpleHazelcastTest {
	public static void main(String[] args) {
		HazelcastInstance hz = Hazelcast.newHazelcastInstance();
		System.out.println("Hazelcast arrancado: " + hz.getName());
		hz.shutdown();
	}
}
