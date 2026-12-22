package br.com.xmldanfse;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Leiautes 1.01 e 1.02 da NFS-e Nacional, que convivem em producao desde 08/12/2026. As notas
 * {@code nfse-leiaute-1.01.xml} e {@code nfse-leiaute-1.02.xml} trazem os mesmos dados, cada uma no
 * seu leiaute, e todo campo do DANFSe tem um valor proprio: um caminho errado no leitor, ou dois
 * campos trocados, muda o modelo e o teste falha.
 *
 * <p>O total de ajustes do ISSQN e 100,00 nas duas, por caminhos diferentes: no 1.01, 60,00 de
 * {@code vDR} mais o reembolso de 40,00 ({@code vCalcReeRepRes}, NT 008 v1.02); no 1.02, 100,00 de
 * {@code vAjusteBCISSQN}, com o reembolso fora ({@code vCalcAjusteBCIBSCBS}, NT 008 v1.03.01). Nos dois,
 * o reembolso entra nas exclusoes da base do IBS/CBS.
 */
class LeiautesTest {

    private static final Path RECURSOS = Path.of("src/test/resources");

    private static String xml(String recurso) throws IOException {
        return Files.readString(RECURSOS.resolve(recurso));
    }

    static List<String> exemplos() throws IOException {
        try (Stream<Path> arquivos = Files.list(RECURSOS)) {
            return arquivos.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".xml")).sorted().toList();
        }
    }

    /** Um exemplo fora do esquema esconde defeito do leitor: a nota real tem os campos em outro lugar. */
    @ParameterizedTest
    @MethodSource("exemplos")
    void exemploSegueOEsquemaOficial(String recurso) throws Exception {
        assertEquals(List.of(), XsdOficial.erros(xml(recurso)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.01", "1.02"})
    void leTodosOsCamposDoDanfse(String leiaute) throws Exception {
        String xml = xml("nfse-leiaute-" + leiaute + ".xml");
        assertEquals(leiaute, XsdOficial.versao(xml));
        assertEquals(esperado(), NfseXmlReader.read(xml));
    }

    @Test
    void osDoisLeiautesGeramOMesmoDocumento() throws Exception {
        assertEquals(
            DanfseHtmlRenderer.render(NfseXmlReader.read(xml("nfse-leiaute-1.01.xml")), null),
            DanfseHtmlRenderer.render(NfseXmlReader.read(xml("nfse-leiaute-1.02.xml")), null));
    }

    /**
     * O total de ajustes fecha com a base de calculo do ISSQN de cada Anexo I. No v1.01: vBC = vServ -
     * descIncond - (vDR ou vCalcDR) - BM - vCalcReeRepRes. No v1.02: vBC = vServ - descIncond -
     * (vAjusteBCISSQN + vCalcAjusteBCISSQN) - BM.
     */
    @ParameterizedTest
    @ValueSource(strings = {"1.01", "1.02"})
    void totalDeAjustesFechaComABaseDeCalculoDoIssqn(String leiaute) throws Exception {
        Danfse d = NfseXmlReader.read(xml("nfse-leiaute-" + leiaute + ".xml"));
        Danfse.TributacaoMunicipal t = d.tributacaoMunicipal();
        BigDecimal base = d.valores().valorServico()
            .subtract(t.descontoIncondicionado())
            .subtract(t.totalDeducoesReducoes())
            .subtract(t.calculoBeneficioMunicipal());
        assertEquals(0, base.compareTo(t.baseCalculo()), "base calculada: " + base);
    }

    private static Danfse esperado() {
        return new Danfse(
            "31062002211222333000181000000000050126120000000011",
            true,
            new Danfse.Identificacao(
                "501",
                LocalDate.of(2026, 12, 9),
                OffsetDateTime.parse("2026-12-10T10:00:00-03:00"),
                "77",
                "900",
                OffsetDateTime.parse("2026-12-10T09:59:00-03:00"),
                "Prestador",
                "NFS-e Gerada",
                "NFS-e regular",
                "Belo Horizonte",
                "Ambiente Nacional",
                "Produção Restrita",
                "Contagem"),
            new Danfse.Pessoa(
                "11222333000181", null, null, "1111111", "PRESTADORA FICTICIA LTDA",
                "3111111111", "prestador@exemplo.com.br",
                new Danfse.Endereco("Rua do Prestador", "10", "Sala 11", "Bairro do Prestador",
                    "3106200", "Belo Horizonte", "MG", "30110000"),
                "Optante - Microempresa ou Empresa de Pequeno Porte (ME/EPP)",
                "Regime de apuração dos tributos federais e municipal pelo SN"),
            new Danfse.Pessoa(
                null, "11144477735", null, "2222222", "TOMADOR FICTICIO",
                "3122222222", "tomador@exemplo.com.br",
                new Danfse.Endereco("Rua do Tomador", "20", "Sala 21", "Bairro do Tomador",
                    "3118601", "Contagem", null, "32010000"),
                null, null),
            new Danfse.Pessoa(
                "22333444000181", null, null, null, "DESTINATARIA FICTICIA LTDA",
                "2133333333", "destinatario@exemplo.com.br",
                // O XML nao traz o nome deste municipio: o modelo guarda o codigo.
                new Danfse.Endereco("Avenida do Destinatario", "30", "Sala 31", "Bairro do Destinatario",
                    "3304557", "3304557", null, "20040002"),
                null, null),
            new Danfse.Pessoa(
                null, null, "PT123456789", "4444444", "INTERMEDIARIA DO EXTERIOR",
                "351211111111", "intermediario@exemplo.com.br",
                new Danfse.Endereco("Rua do Intermediario", "40", "Sala 41", "Bairro do Intermediario",
                    null, "Lisboa", null, "1100-148"),
                null, null),
            new Danfse.Servico(
                "170101",
                "Descricao nacional ficticia.",
                "005",
                "Descricao municipal ficticia.",
                "114021100",
                "Descricao NBS ficticia.",
                "3118601",
                "Contagem",
                // cPaisPrestacao so vem quando nao ha municipio da prestacao.
                null,
                "Servico ficticio para conferir a leitura dos dois leiautes."),
            new Danfse.TributacaoMunicipal(
                "Operação Tributável",
                "3106200",
                "Belo Horizonte",
                "AR",
                "Sociedade de Profissionais",
                "Livros, jornais, periódicos e o papel destinado a sua impressão",
                "Exigibilidade Suspensa por Processo Administrativo",
                "000000000000000000000000000666",
                "Redução da Base de Cálculo (%)",
                valor("30.00"),
                // 1.01: vDR 60,00 + vCalcReeRepRes 40,00; 1.02: vAjusteBCISSQN 100,00.
                valor("100.00"),
                valor("50.00"),
                valor("820.00"),
                valor("2.00"),
                "Retido pelo Tomador",
                valor("16.40")),
            new Danfse.TributacaoFederal(
                valor("15.00"),
                valor("11.00"),
                valor("10.00"),
                valor("6.50"),
                valor("30.00"),
                "8",
                "PIS/COFINS Não Retidos, CSLL Retido"),
            new Danfse.IbsCbs(
                "200",
                "200052",
                "050101",
                "3118601",
                "Contagem",
                // 50,00 de desconto + 40,00 de reembolso + 16,40 de ISSQN + 6,50 de PIS + 30,00 de COFINS.
                valor("142.90"),
                valor("857.10"),
                valor("10.00"),
                valor("20.00"),
                valor("30.00"),
                valor("0.10"),
                valor("0.05"),
                valor("0.04"),
                valor("0.34"),
                valor("0.09"),
                valor("0.77"),
                valor("1.11"),
                valor("0.90"),
                valor("0.63"),
                valor("5.40"),
                valor("877.60")),
            new Danfse.Valores(
                valor("1000.00"),
                valor("50.00"),
                valor("20.00"),
                valor("52.40"),
                valor("877.60")),
            new Danfse.TotaisTributos(
                valor("134.50"),
                valor("1.10"),
                valor("21.80"),
                null,
                null,
                null,
                null,
                false),
            "Inf. Cont.: Informacao do contribuinte."
                + " | NFS-e Subst.: 31062002211222333000181000000000050026120000000010"
                + " | Doc. Ref.: CONTRATO-444"
                + " | Cod. Obra: OBRA-111"
                + " | Insc. Imob.: IMOVEL-777"
                + " | Cod. Evt.: EVENTO-222"
                + " | Doc. Tec.: ART-333"
                + " | Núm. Ped.: PEDIDO-555"
                + " | Item Ped.: 10, 20"
                + " | Inf. A. T. Mun.: Informacao do municipio.");
    }

    private static BigDecimal valor(String texto) {
        return new BigDecimal(texto);
    }
}
