import java.util.ArrayList;
import java.util.LinkedList;

public class HostMap {

    // PDF mentions large cases have up to 100,000 commands/hosts, so 200k reduces collisions
    private static final int MAP_CAPACITY = 200000;
    private LinkedList<Host>[] table;
    private ArrayList<Host> hostList;

    @SuppressWarnings("unchecked")
    public HostMap() {
        table = new LinkedList[MAP_CAPACITY];
        hostList = new ArrayList<>();
    }

    private int getHash(String key) {
        return (key.hashCode() & 0x7FFFFFFF) % MAP_CAPACITY;
    }

    public void put(Host host) {
        int idx = getHash(host.id);
        if (table[idx] == null) {
            table[idx] = new LinkedList<>();
        }
        table[idx].add(host);
        hostList.add(host);
    }

    public Host get(String id) {
        int idx = getHash(id);
        if (table[idx] == null) {
            return null;
        }
        // Handle collisions
        for (Host h : table[idx]) {
            if (h.id.equals(id)) {
                return h;
            }
        }
        return null;
    }

    // Helper for iterating nicely in Analyzer
    public ArrayList<Host> getAllHosts() {
        return hostList;
    }
}