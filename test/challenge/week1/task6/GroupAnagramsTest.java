package challenge.week1.task6;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GroupAnagramsTest {

    private final GroupAnagrams solution = new GroupAnagrams();

    /** Order of groups and of words inside a group does not matter. */
    private Set<Set<String>> groups(String... words) {
        return solution.groupAnagrams(words).stream().map(Set::copyOf).collect(Collectors.toSet());
    }

    @Test
    void examples() {
        assertEquals(Set.of(Set.of("bat"), Set.of("nat", "tan"), Set.of("ate", "eat", "tea")),
                groups("eat", "tea", "tan", "ate", "nat", "bat"));
        assertEquals(List.of(List.of("")), solution.groupAnagrams(new String[]{""}));
        assertEquals(List.of(List.of("a")), solution.groupAnagrams(new String[]{"a"}));
    }
}
