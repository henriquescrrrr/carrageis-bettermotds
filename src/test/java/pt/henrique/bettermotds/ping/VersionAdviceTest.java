package pt.henrique.bettermotds.ping;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VersionAdviceTest {
    @Test
    void warnsForEveryProtocolFrom1211Through263() {
        var advice = new VersionAdvice(true, 767, 777, "warning");
        for (int protocol = 767; protocol <= 777; protocol++) {
            assertTrue(advice.appliesTo(protocol), "protocol " + protocol);
        }
    }

    @Test
    void keepsCurrentOlderAndUnknownClientsOutOfWarningRange() {
        var advice = new VersionAdvice(true, 767, 777, "warning");
        for (int protocol : new int[] {-1, 0, 766, 778, 779, 1073741825}) {
            assertFalse(advice.appliesTo(protocol), "protocol " + protocol);
        }
    }

    @Test
    void disablingAdvicePreservesNormalMotds() {
        assertFalse(new VersionAdvice(false, 767, 777, "warning").appliesTo(769));
    }
}
