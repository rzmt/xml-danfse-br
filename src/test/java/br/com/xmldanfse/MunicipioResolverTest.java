package br.com.xmldanfse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class MunicipioResolverTest {

    /** O nome vindo do IBGE entra pelo cache, entao o teste percorre o caminho real sem usar a rede. */
    @Test
    void nomeVindoDoIbgeSaiNoFormatoMunicipioBarraUf() throws Exception {
        String xml;
        try (var in = getClass().getResourceAsStream("/nfse-leiaute-1.02.xml")) {
            xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        var cache = MunicipioResolver.cache();
        String antes = System.getProperty("xmldanfse.ibge");
        cache.guardar("3304557", "Rio de Janeiro - RJ");
        System.setProperty("xmldanfse.ibge", "true");
        try {
            String html = DanfseHtmlRenderer.render(NfseXmlReader.read(xml), "qr");
            assertTrue(html.contains("Rio de Janeiro / RJ"), "NT 008, item 2.4.5: Município / UF");
        } finally {
            cache.esquecer("3304557");
            if (antes == null) {
                System.clearProperty("xmldanfse.ibge");
            } else {
                System.setProperty("xmldanfse.ibge", antes);
            }
        }
    }

    @Test
    void derivaSiglaDaUfDosDoisPrimeirosDigitosDoCodigoIbge() {
        assertEquals("SP", MunicipioResolver.uf("3550308"), "Sao Paulo");
        assertEquals("MT", MunicipioResolver.uf("5105101"), "codigo do MT");
        assertEquals("DF", MunicipioResolver.uf("5300108"), "Brasilia");
        assertEquals("RS", MunicipioResolver.uf("4314902"), "Porto Alegre");
    }

    @Test
    void ufNulaQuandoCodigoInvalidoOuDesconhecido() {
        assertNull(MunicipioResolver.uf(null));
        assertNull(MunicipioResolver.uf(""));
        assertNull(MunicipioResolver.uf("123"), "codigo curto demais");
        assertNull(MunicipioResolver.uf("9999999"), "prefixo 99 nao e UF");
        assertNull(MunicipioResolver.uf("abcdefg"));
    }

    // ---- cache das consultas ao IBGE ----

    @Test
    void depoisDeUmaFalhaAConsultaVoltaPassadaAEspera() {
        AtomicLong agora = new AtomicLong();
        AtomicInteger consultas = new AtomicInteger();
        var cache = new MunicipioResolver.Cache(codigo -> consultas.incrementAndGet() == 1
            ? MunicipioResolver.Consulta.FALHOU
            : new MunicipioResolver.Consulta("Belo Horizonte - MG", false), agora::get);

        assertEquals(Optional.empty(), cache.nome("3106200"), "o IBGE caiu");
        agora.set(Duration.ofMinutes(1).toNanos());
        assertEquals(Optional.empty(), cache.nome("3106200"), "dentro da espera, sem nova consulta");
        assertEquals(1, consultas.get());

        agora.set(MunicipioResolver.ESPERA_APOS_FALHA.toNanos());
        assertEquals(Optional.of("Belo Horizonte - MG"), cache.nome("3106200"), "o IBGE voltou");
        agora.set(Duration.ofDays(1).toNanos());
        assertEquals(Optional.of("Belo Horizonte - MG"), cache.nome("3106200"));
        assertEquals(2, consultas.get(), "o nome fica guardado");
    }

    /**
     * Numa queda do IBGE, um lote com mais municipios do que cabem numa espera paga no maximo um timeout a
     * cada cinco minutos. Com a espera por codigo, seria um timeout por municipio a cada cinco minutos.
     */
    @Test
    void umaFalhaSuspendeAsConsultasDeTodosOsCodigos() {
        AtomicLong agora = new AtomicLong();
        AtomicInteger consultas = new AtomicInteger();
        var cache = new MunicipioResolver.Cache(codigo -> {
            consultas.incrementAndGet();
            return MunicipioResolver.Consulta.FALHOU;
        }, agora::get);
        cache.guardar("3106200", "Belo Horizonte - MG");

        long passo = Duration.ofMillis(100).toNanos();
        for (int nota = 0; nota < 12_000; nota++) { // 20 minutos, uma nota a cada 100 ms, 150 municipios
            assertEquals(Optional.empty(), cache.nome(String.valueOf(5_000_000 + nota % 150)));
            agora.addAndGet(passo);
        }
        assertEquals(4, consultas.get(), "uma consulta a cada cinco minutos: aos 0, 5, 10 e 15 minutos");
        assertEquals(Optional.of("Belo Horizonte - MG"), cache.nome("3106200"), "o nome guardado não espera");
    }

    @Test
    void consultaInterrompidaNaoSuspendeAsOutras() {
        AtomicInteger consultas = new AtomicInteger();
        var cache = new MunicipioResolver.Cache(codigo -> {
            if (consultas.incrementAndGet() == 1) {
                Thread.currentThread().interrupt(); // o que o consultarIbge faz quando a thread e interrompida
                return MunicipioResolver.Consulta.FALHOU;
            }
            return new MunicipioResolver.Consulta("Contagem - MG", false);
        }, () -> 0L);

        try {
            assertEquals(Optional.empty(), cache.nome("3106200"));
            assertTrue(Thread.currentThread().isInterrupted(), "o sinal de interrupção continua na thread");
        } finally {
            Thread.interrupted(); // limpa o sinal para os outros testes
        }
        assertEquals(Optional.of("Contagem - MG"), cache.nome("3118601"), "sem espera depois da interrupção");
        assertEquals(2, consultas.get());
    }

    @Test
    void consultarIbgeInterrompidoDevolveOSinalAThread() {
        try {
            var consulta = MunicipioResolver.consultarIbge("3106200", req -> {
                throw new InterruptedException(); // como o HttpClient, que limpa o sinal ao lancar
            });
            assertSame(MunicipioResolver.Consulta.FALHOU, consulta);
            assertTrue(Thread.currentThread().isInterrupted(), "o sinal de interrupção volta para a thread");
        } finally {
            Thread.interrupted(); // limpa o sinal para os outros testes
        }
    }

    @Test
    void consultarIbgeComErroDeRedeFalhaSemTocarNoSinal() {
        var consulta = MunicipioResolver.consultarIbge("3106200", req -> {
            throw new java.net.ConnectException("offline");
        });
        assertSame(MunicipioResolver.Consulta.FALHOU, consulta);
        assertFalse(Thread.currentThread().isInterrupted());
    }

    @Test
    void codigoQueOIbgeNaoConheceNaoEConsultadoDeNovo() {
        AtomicLong agora = new AtomicLong();
        AtomicInteger consultas = new AtomicInteger();
        var cache = new MunicipioResolver.Cache(codigo -> {
            consultas.incrementAndGet();
            return MunicipioResolver.Consulta.DESCONHECIDO;
        }, agora::get);

        assertEquals(Optional.empty(), cache.nome("9999999"));
        agora.set(Duration.ofDays(1).toNanos());
        assertEquals(Optional.empty(), cache.nome("9999999"));
        assertEquals(1, consultas.get());
    }

    @Test
    void respostaDoIbgeSeparaCodigoDesconhecidoDeFalha() {
        String bh = "{\"id\":3106200,\"nome\":\"Belo Horizonte\",\"microrregiao\":{\"nome\":\"Belo Horizonte\","
            + "\"mesorregiao\":{\"UF\":{\"sigla\":\"MG\",\"nome\":\"Minas Gerais\",\"regiao\":{\"sigla\":\"SE\"}}}}}";
        assertEquals("Belo Horizonte - MG", MunicipioResolver.interpretar(200, bh).nome());
        assertFalse(MunicipioResolver.interpretar(200, bh).falhou());

        assertEquals(MunicipioResolver.Consulta.DESCONHECIDO, MunicipioResolver.interpretar(200, "[]"),
            "o IBGE responde [] para um código que não existe");
        assertEquals(MunicipioResolver.Consulta.FALHOU, MunicipioResolver.interpretar(503, "[]"));
        assertEquals(MunicipioResolver.Consulta.FALHOU, MunicipioResolver.interpretar(200, ""));
        assertEquals(MunicipioResolver.Consulta.FALHOU, MunicipioResolver.interpretar(200, null));
        assertEquals(MunicipioResolver.Consulta.FALHOU, MunicipioResolver.interpretar(200, "{\"erro\":true}"));
    }
}
