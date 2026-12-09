package br.jus.tjba.aclp.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.Duration;

/**
 * Self-Ping: o Render (plano gratuito) desliga o servico depois de 15 minutos
 * sem requisicoes de fora. A cada 10 minutos o servico chama o proprio endereco
 * publico, em /actuator/health — que tambem consulta o banco, o que conta como
 * atividade para o Supabase nao pausar o projeto.
 *
 * Limite: se o servico ja estiver dormindo, ele nao se acorda sozinho. Para isso
 * existe o workflow .github/workflows/manter-acordado.yml, que chama de fora.
 *
 * Horario: aclp.self-ping.cron (padrao: o dia todo). Para voltar ao horario de
 * expediente: ACLP_SELF_PING_CRON="0 0/10 8-13 * * MON-FRI".
 */
@Component
public class SelfPingScheduler {

    private static final Logger log = LoggerFactory.getLogger(SelfPingScheduler.class);

    private final RestTemplate restTemplate;
    private final String alvo;

    public SelfPingScheduler(
            @Value("${aclp.self-ping.enabled:false}") boolean enabled,
            @Value("${aclp.self-ping.url:}") String selfUrl) {
        this.alvo = enabled ? alvo(selfUrl) : null;
        this.restTemplate = new RestTemplateBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .readTimeout(Duration.ofSeconds(10))
                .build();

        if (alvo != null) log.info("Self-Ping habilitado: {}", alvo);
        else if (enabled) log.warn("Self-Ping habilitado mas sem URL (ACLP_SELF_PING_URL ou RENDER_EXTERNAL_URL)");
    }

    /** Endereco chamado: so o dominio vira dominio + /actuator/health; vazio vira null. */
    static String alvo(String url) {
        if (url == null || url.isBlank()) return null;
        String limpa = url.trim().replaceAll("/+$", "");
        String caminho = URI.create(limpa).getPath();
        return caminho == null || caminho.isEmpty() ? limpa + "/actuator/health" : limpa;
    }

    @Scheduled(cron = "${aclp.self-ping.cron:0 0/10 * * * *}", zone = "America/Bahia")
    public void ping() {
        if (alvo == null) return;
        try {
            restTemplate.getForObject(alvo, String.class);
            log.debug("Self-Ping OK");
        } catch (Exception e) {
            // health 503 cai aqui: banco fora do ar aparece no log do Render
            log.warn("Self-Ping falhou: {}", e.getMessage());
        }
    }
}
