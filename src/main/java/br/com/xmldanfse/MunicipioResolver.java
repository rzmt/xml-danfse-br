package br.com.xmldanfse;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolve o nome ("Cidade - UF") de um código IBGE de município consultando a API pública do IBGE,
 * para os municípios que o XML da NFS-e não traz por nome (ex.: tomador em outra cidade).
 *
 * <p>Robusto por design: resultado em cache em memória, timeout curto e <b>fallback gracioso</b> —
 * se o IBGE estiver indisponível/offline, retorna vazio e o DANFSe mostra o próprio código. Nunca
 * lança exceção que quebre a geração do PDF. Uma falha da consulta não fica no cache para sempre: ela
 * suspende as consultas de todos os códigos por cinco minutos, e depois elas voltam. Numa queda do IBGE,
 * um lote de PDFs espera no máximo um timeout a cada cinco minutos, seja quantos forem os municípios.
 */
public final class MunicipioResolver {

    private static final String API = "https://servicodados.ibge.gov.br/api/v1/localidades/municipios/";
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private static final Pattern NOME = Pattern.compile("\"nome\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern SIGLA = Pattern.compile("\"sigla\"\\s*:\\s*\"([^\"]+)\"");

    /** Quanto tempo as consultas ficam suspensas depois de uma falha. */
    static final Duration ESPERA_APOS_FALHA = Duration.ofMinutes(5);

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    // Cache compartilhado entre gerações.
    private static final Cache CACHE = new Cache(MunicipioResolver::consultarIbge, System::nanoTime);

    // Os dois primeiros digitos do codigo IBGE do municipio identificam a UF (tabela fixa do IBGE).
    private static final Map<String, String> UF_POR_PREFIXO = Map.ofEntries(
        Map.entry("11", "RO"), Map.entry("12", "AC"), Map.entry("13", "AM"), Map.entry("14", "RR"),
        Map.entry("15", "PA"), Map.entry("16", "AP"), Map.entry("17", "TO"), Map.entry("21", "MA"),
        Map.entry("22", "PI"), Map.entry("23", "CE"), Map.entry("24", "RN"), Map.entry("25", "PB"),
        Map.entry("26", "PE"), Map.entry("27", "AL"), Map.entry("28", "SE"), Map.entry("29", "BA"),
        Map.entry("31", "MG"), Map.entry("32", "ES"), Map.entry("33", "RJ"), Map.entry("35", "SP"),
        Map.entry("41", "PR"), Map.entry("42", "SC"), Map.entry("43", "RS"), Map.entry("50", "MS"),
        Map.entry("51", "MT"), Map.entry("52", "GO"), Map.entry("53", "DF"));

    private MunicipioResolver() {
    }

    /**
     * Sigla da UF a partir do codigo IBGE do municipio, sem consultar a rede. A NT 008 exige a
     * sigla em varios blocos (itens 2.1.3 a 2.1.8 e 2.1.10) e o XML nem sempre traz a tag UF,
     * mas o codigo do municipio esta sempre presente nesses pontos.
     *
     * @return a sigla, ou {@code null} se o codigo nao for um codigo IBGE de municipio valido
     */
    public static String uf(String codigoMunicipio) {
        if (codigoMunicipio == null || !codigoMunicipio.matches("\\d{7}")) {
            return null;
        }
        return UF_POR_PREFIXO.get(codigoMunicipio.substring(0, 2));
    }

    /**
     * Retorna "Cidade - UF" para o código IBGE, ou vazio se não resolver (offline/desconhecido).
     * Desative a consulta ao IBGE com {@code -Dxmldanfse.ibge=false} (modo offline).
     */
    public static Optional<String> resolver(String codigoMunicipio) {
        if (codigoMunicipio == null || !codigoMunicipio.matches("\\d{7}")) {
            return Optional.empty();
        }
        if ("false".equalsIgnoreCase(System.getProperty("xmldanfse.ibge"))) {
            return Optional.empty();
        }
        return CACHE.nome(codigoMunicipio);
    }

    private static Consulta consultarIbge(String codigo) {
        return consultarIbge(codigo, req -> HTTP.send(req, HttpResponse.BodyHandlers.ofString()));
    }

    /** O envio vem de fora so para os testes simularem a rede, sem consultar o IBGE. */
    static Consulta consultarIbge(String codigo, Envio envio) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(API + codigo))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> resp = envio.enviar(req);
            return interpretar(resp.statusCode(), resp.body());
        } catch (InterruptedException interrupcao) {
            // Interrupcao nao e falha do IBGE: o sinal volta para a thread, e o Cache nao suspende as consultas.
            Thread.currentThread().interrupt();
            return Consulta.FALHOU;
        } catch (Exception exception) {
            return Consulta.FALHOU; // offline / timeout / erro: fallback gracioso
        }
    }

    @FunctionalInterface
    interface Envio {
        HttpResponse<String> enviar(HttpRequest req) throws IOException, InterruptedException;
    }

    /** O IBGE responde 200 com {@code []} para um código que não existe; o resto que não traz nome é falha. */
    static Consulta interpretar(int status, String corpo) {
        if (status != 200 || corpo == null || corpo.isBlank()) {
            return Consulta.FALHOU;
        }
        // 1o "nome" = municipio; 1o "sigla" = UF (vem antes da sigla da regiao).
        Matcher mNome = NOME.matcher(corpo);
        Matcher mSigla = SIGLA.matcher(corpo);
        if (!mNome.find()) {
            return corpo.strip().equals("[]") ? Consulta.DESCONHECIDO : Consulta.FALHOU;
        }
        String nome = mNome.group(1);
        return new Consulta(mSigla.find() ? nome + " - " + mSigla.group(1) : nome, false);
    }

    /** Resposta de uma consulta: o nome, nenhum nome (código desconhecido) ou falha. */
    record Consulta(String nome, boolean falhou) {
        static final Consulta DESCONHECIDO = new Consulta(null, false);
        static final Consulta FALHOU = new Consulta(null, true);
    }

    /**
     * Guarda para sempre o nome e o código que o IBGE não conhece. Uma falha suspende as consultas de
     * todos os códigos por {@code ESPERA_APOS_FALHA}; a consulta que termina com a thread interrompida
     * não conta como falha.
     */
    static final class Cache {
        private final Map<String, String> nomes = new ConcurrentHashMap<>(); // "" = código desconhecido
        private volatile Long ultimaFalha; // instante (relogioNanos) da última falha, de qualquer código
        private final Function<String, Consulta> fonte;
        private final LongSupplier relogioNanos;

        Cache(Function<String, Consulta> fonte, LongSupplier relogioNanos) {
            this.fonte = fonte;
            this.relogioNanos = relogioNanos;
        }

        Optional<String> nome(String codigo) {
            String guardado = nomes.get(codigo);
            if (guardado != null) {
                return guardado.isEmpty() ? Optional.empty() : Optional.of(guardado);
            }
            Long falha = ultimaFalha;
            if (falha != null && relogioNanos.getAsLong() - falha < ESPERA_APOS_FALHA.toNanos()) {
                return Optional.empty();
            }
            Consulta consulta = fonte.apply(codigo);
            if (consulta.falhou()) {
                if (!Thread.currentThread().isInterrupted()) {
                    ultimaFalha = relogioNanos.getAsLong();
                }
                return Optional.empty();
            }
            nomes.put(codigo, consulta.nome() == null ? "" : consulta.nome());
            return Optional.ofNullable(consulta.nome());
        }

        /** Só para os testes: põe um nome no cache, sem consultar o IBGE. */
        void guardar(String codigo, String nome) {
            nomes.put(codigo, nome);
        }

        void esquecer(String codigo) {
            nomes.remove(codigo);
        }
    }

    /** Só para os testes: o cache que {@link #resolver(String)} usa. */
    static Cache cache() {
        return CACHE;
    }
}
