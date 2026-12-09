package br.jus.tjba.aclp.scheduler;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SelfPingSchedulerTest {

    @Test
    void alvoCompletaODominioERespeitaUrlComCaminho() {
        assertEquals("https://x.onrender.com/actuator/health", SelfPingScheduler.alvo("https://x.onrender.com"));
        assertEquals("https://x.onrender.com/actuator/health", SelfPingScheduler.alvo(" https://x.onrender.com/ "));
        assertEquals("https://x.onrender.com/api/auth/health", SelfPingScheduler.alvo("https://x.onrender.com/api/auth/health"));
        assertNull(SelfPingScheduler.alvo(""));
        assertNull(SelfPingScheduler.alvo(null));
    }
}
