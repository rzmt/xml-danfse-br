package br.com.xmldanfse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * De onde sai cada campo quando ha mais de um lugar possivel no XML. Cada teste monta so o trecho que
 * interessa a partir do exemplo simples.
 */
class CaminhosDoXmlTest {

    private static final String PROPRIO_TOMADOR = "O DESTINATÁRIO É O PRÓPRIO TOMADOR/ADQUIRENTE DA OPERAÇÃO";
    private static final String NAO_IDENTIFICADO = "DESTINATÁRIO DA OPERAÇÃO NÃO IDENTIFICADO NA NFS-e";

    private static String exemplo() throws IOException {
        return NfseXmlReaderTest.xmlExemplo();
    }

    private static String html(String xml) {
        return DanfseHtmlRenderer.render(NfseXmlReader.read(xml), null);
    }

    private static void assertValor(String esperado, BigDecimal valor) {
        assertNotNull(valor, "esperado " + esperado);
        assertEquals(0, new BigDecimal(esperado).compareTo(valor), "veio: " + valor);
    }

    // ---- destinatario ----

    @Test
    void indDestZeroImprimeQueODestinatarioEOProprioTomador() throws Exception {
        // indDest=0 significa tomador = destinatario, e nesse caso o grupo dest nao vem no XML.
        String no102 = exemplo().replace("<serv>", "<indDest>0</indDest><serv>");
        String no101 = exemplo().replace("</infDPS>", "<IBSCBS><indDest>0</indDest></IBSCBS></infDPS>");
        for (String xml : new String[]{no102, no101}) {
            Danfse d = NfseXmlReader.read(xml);
            assertEquals(d.tomador(), d.destinatario());
            assertTrue(html(xml).contains(PROPRIO_TOMADOR));
            assertFalse(html(xml).contains(NAO_IDENTIFICADO));
        }
    }

    @Test
    void indDestZeroValeParaTomadorSemDocumento() throws Exception {
        // Tomador do exterior sem NIF: cNaoNIF no lugar do documento.
        String xml = exemplo()
            .replace("<CPF>11144477735</CPF>", "<cNaoNIF>1</cNaoNIF>")
            .replace("<serv>", "<indDest>0</indDest><serv>");
        assertTrue(html(xml).contains(PROPRIO_TOMADOR));
    }

    @Test
    void indDestZeroSemTomadorContinuaNaoIdentificado() throws Exception {
        String xml = exemplo()
            .replaceAll("(?s)<toma>.*</toma>", "")
            .replace("<serv>", "<indDest>0</indDest><serv>");
        assertNull(NfseXmlReader.read(xml).destinatario());
        assertTrue(html(xml).contains(NAO_IDENTIFICADO));
    }

    @Test
    void semIndDestEDestODestinatarioNaoEIdentificado() throws Exception {
        assertNull(NfseXmlReader.read(exemplo()).destinatario());
        assertTrue(html(exemplo()).contains(NAO_IDENTIFICADO));
    }

    // ---- prestador ----

    @ParameterizedTest
    @CsvSource({"2, Tomador", "3, Intermediário"})
    void notaEmitidaPorOutraPessoaTrazOPrestadorDaDps(String tpEmit, String emitente) throws Exception {
        // Nessas notas infNFSe/emit descreve o tomador ou o intermediario. O prestador e infDPS/prest.
        String pessoa = "<CPF>11144477735</CPF><xNome>QUEM EMITIU</xNome><end><endNac><cMun>3106200</cMun>"
            + "<CEP>30110000</CEP></endNac><xLgr>Rua B</xLgr><nro>2</nro><xBairro>Centro</xBairro></end>";
        String xml = exemplo()
            .replace("<tpEmit>1</tpEmit>", "<tpEmit>" + tpEmit + "</tpEmit>")
            .replace("<xNome>EMPRESA EXEMPLO LTDA</xNome>", "<xNome>QUEM EMITIU</xNome>")
            .replaceAll("(?s)<toma>.*</toma>",
                "<toma>" + pessoa + "</toma><interm>" + pessoa + "</interm>")
            .replace("<xLocEmi>Sao Paulo</xLocEmi>", "<xLocEmi>Belo Horizonte</xLocEmi>")
            .replaceAll("(?s)(<prest>\\s*<CNPJ>)\\d+(</CNPJ>\\s*<IM>\\d+</IM>)", "$198765432000188$2"
                + "<xNome>PRESTADOR DE VERDADE</xNome><end><endNac><cMun>3550308</cMun><CEP>01001000</CEP></endNac>"
                + "<xLgr>Rua C</xLgr><nro>3</nro><xBairro>Se</xBairro></end>");
        Danfse d = NfseXmlReader.read(xml);
        assertEquals(emitente, d.identificacao().emitente());
        assertEquals("98765432000188", d.prestador().cnpj());
        assertEquals("PRESTADOR DE VERDADE", d.prestador().nome());
        assertTrue(d.prestador().regimeSimplesNacional().contains("ME/EPP"));
        assertTrue(html(xml).contains("Município: Belo Horizonte - MG"),
            "o cabecalho traz a UF de quem emitiu, nao a do prestador");
    }

    @Test
    void contatoDoPrestadorVemDaDpsQuandoFaltaNoEmit() throws Exception {
        String xml = exemplo()
            .replace("<fone>1133334444</fone>", "")
            .replace("<email>contato@empresaexemplo.com.br</email>", "")
            .replaceAll("(?s)(<prest>.*?<IM>\\d+</IM>)", "$1<fone>1122223333</fone><email>dps@exemplo.com.br</email>");
        Danfse.Pessoa p = NfseXmlReader.read(xml).prestador();
        assertEquals("1122223333", p.telefone());
        assertEquals("dps@exemplo.com.br", p.email());
        assertEquals("EMPRESA EXEMPLO LTDA", p.nome());
    }

    // ---- enderecos e documentos ----

    @Test
    void enderecoNoExteriorMostraACidade() throws Exception {
        String xml = exemplo().replaceAll("(?s)<endNac>\\s*<cMun>3550308</cMun>\\s*<CEP>01001000</CEP>\\s*</endNac>",
            "<endExt><cPais>PT</cPais><cEndPost>1100-148</cEndPost><xCidade>Lisboa</xCidade>"
                + "<xEstProvReg>Lisboa</xEstProvReg></endExt>");
        Danfse.Endereco e = NfseXmlReader.read(xml).tomador().endereco();
        assertEquals("Lisboa", e.municipio());
        assertEquals("1100-148", e.cep());
        assertNull(e.codigoMunicipio());
        assertTrue(html(xml).contains("<div class=\"val\">Lisboa</div>"));
    }

    @Test
    void cnpjAlfanumericoSaiComMascara() throws Exception {
        String xml = exemplo().replace("<CPF>11144477735</CPF>", "<CNPJ>12ABC34501DE35</CNPJ>");
        assertTrue(html(xml).contains("12.ABC.345/01DE-35"));
        assertTrue(html(xml).contains("12.345.678/0001-99"), "o CNPJ so com digitos nao muda");
    }

    // ---- ISSQN ----

    @Test
    void notaSemGrupoDeTributosNaoEstaSujeitaAoIssqn() throws Exception {
        String xml = exemplo().replaceAll("(?s)<trib>.*</trib>", "").replace("010101", "990101");
        assertNull(NfseXmlReader.read(xml).tributacaoMunicipal());
        assertTrue(html(xml).contains("TRIBUTAÇÃO MUNICIPAL (ISSQN) - OPERAÇÃO NÃO SUJEITA AO ISSQN"));

        String comIssqn = xml.replace("<vLiq>", "<vISSQN>5.00</vISSQN><vLiq>");
        assertValor("5.00", NfseXmlReader.read(comIssqn).tributacaoMunicipal().issqnApurado());
    }

    // ---- ajustes de base de calculo ----

    /**
     * O ajuste do IBS/CBS entra no total do ISSQN so no 1.01 (vCalcReeRepRes, NT 008 v1.02 e vBC do Anexo I
     * v1.01). No 1.02 fica fora (NT 008 v1.03.01 e vBC do Anexo I v1.02). Nos dois, ele continua nas exclusoes
     * da base do IBS/CBS.
     */
    @ParameterizedTest(name = "{0} + {1} = {2}")
    @CsvSource({
        // 1.01
        "<vDedRed><vDR>100.00</vDR></vDedRed>,                           <vCalcReeRepRes>40.00</vCalcReeRepRes>,           140.00",
        "'',                                                             <vCalcReeRepRes>40.00</vCalcReeRepRes>,           40.00",
        // 1.02
        "<vAjusteBC><vAjusteBCISSQN>100.00</vAjusteBCISSQN></vAjusteBC>, <vCalcAjusteBCIBSCBS>40.00</vCalcAjusteBCIBSCBS>, 100.00",
    })
    void ajusteDoIbsCbsEntraNoTotalDoIssqnSoNo101(String ajusteDps, String ajusteIbsCbs, String total)
            throws Exception {
        Danfse d = NfseXmlReader.read(comAjustes(ajusteDps, ajusteIbsCbs));
        assertValor(total, d.tributacaoMunicipal().totalDeducoesReducoes());
        assertValor("40.00", d.ibsCbs().exclusoesReducoesBase());
    }

    /**
     * No 1.02, o vCalcAjusteBCIBSCBS fica fora do total mesmo quando a nota tambem traz o vCalcAjusteBCISSQN.
     * Os dois calculados tem valores diferentes para o teste saber qual deles entrou.
     */
    @ParameterizedTest(name = "{0} + calculado do ISSQN {1} = {2}")
    @CsvSource({
        // Sem o informado, so o calculado do ISSQN (a 0.10.1 somava o do IBS/CBS: 70,00).
        "'',                                                             30.00, 30.00",
        // Com o informado, informado + calculado do ISSQN (a 0.10.1 dava informado + IBS/CBS: 140,00).
        "<vAjusteBC><vAjusteBCISSQN>100.00</vAjusteBCISSQN></vAjusteBC>, 30.00, 130.00",
    })
    void no102OCalculadoDoIbsCbsNaoEntraNoTotal(String ajusteDps, String calculadoIssqn, String total)
            throws Exception {
        String xml = comAjustes(ajusteDps, "<vCalcAjusteBCIBSCBS>40.00</vCalcAjusteBCIBSCBS>")
            .replace("<vLiq>", "<vCalcAjusteBCISSQN>" + calculadoIssqn + "</vCalcAjusteBCISSQN><vLiq>");
        assertValor(total, NfseXmlReader.read(xml).tributacaoMunicipal().totalDeducoesReducoes());
    }

    @Test
    void no102SoOAjusteDoIbsCbsDeixaOTotalDoIssqnSemValor() throws Exception {
        String xml = comAjustes("", "<vCalcAjusteBCIBSCBS>40.00</vCalcAjusteBCIBSCBS>");
        Danfse d = NfseXmlReader.read(xml);
        assertNull(d.tributacaoMunicipal().totalDeducoesReducoes(), "sem ajuste do ISSQN, o total fica sem valor");
        assertValor("40.00", d.ibsCbs().exclusoesReducoesBase());
        // Sem BM nem desconto, a linha toda fica sem dado e e suprimida (NT 008 v1.02, Nota 5); com outro
        // dado na linha, o total sairia com traco (Nota 12).
        assertFalse(html(xml).contains("Total Deduções/Reduções"));
    }

    private static String comAjustes(String ajusteDps, String ajusteIbsCbs) throws IOException {
        return exemplo()
            .replace("</vServPrest>", "</vServPrest>" + ajusteDps)
            .replace("<DPS ", "<IBSCBS><valores>" + ajusteIbsCbs + "</valores></IBSCBS><DPS ");
    }

    @ParameterizedTest
    @CsvSource({"vCalcDR", "vCalcAjusteBCISSQN"})
    void semValorNaDpsUsaODeducaoCalculadaNaNfse(String campo) throws Exception {
        String xml = exemplo().replace("<vLiq>", "<" + campo + ">30.00</" + campo + "><vLiq>");
        assertValor("30.00", NfseXmlReader.read(xml).tributacaoMunicipal().totalDeducoesReducoes());
    }

    @Test
    void no102OAjusteInformadoNaDpsEOCalculadoNaNfseSomam() throws Exception {
        // NT 008 v1.03.01 e vBC do Anexo I v1.02: vAjusteBCISSQN + vCalcAjusteBCISSQN. O calculado so traz o
        // ajuste por percentual e por documentos (regra do vCalcAjusteBCISSQN no Anexo I), e a DPS pode
        // informar um valor e documentos juntos. Ver docs/nt008-checklist.md.
        String xml = exemplo()
            .replace("</vServPrest>",
                "</vServPrest><vAjusteBC><vAjusteBCISSQN>100.00</vAjusteBCISSQN></vAjusteBC>")
            .replace("<vLiq>", "<vCalcAjusteBCISSQN>30.00</vCalcAjusteBCISSQN><vLiq>");
        assertValor("130.00", NfseXmlReader.read(xml).tributacaoMunicipal().totalDeducoesReducoes());
    }

    @Test
    void no101OValorInformadoNaDpsPrevaleceSobreOCalculado() throws Exception {
        // NT 008 v1.02: vDR "ou" vCalcDR, sem somar.
        String xml = exemplo()
            .replace("</vServPrest>", "</vServPrest><vDedRed><vDR>100.00</vDR></vDedRed>")
            .replace("<vLiq>", "<vCalcDR>30.00</vCalcDR><vLiq>");
        assertValor("100.00", NfseXmlReader.read(xml).tributacaoMunicipal().totalDeducoesReducoes());
    }

    @Test
    void ajusteDeComercioExteriorEntraNaSomaESaiSemSinal() throws Exception {
        String xml = exemplo()
            .replace("</vServPrest>", "</vServPrest><vDescCondIncond><vDescIncond>10.00</vDescIncond></vDescCondIncond>"
                + "<vAjusteBC><vAjusteBCIBSCBSComExt>-50.00</vAjusteBCIBSCBSComExt></vAjusteBC>")
            .replace("</infDPS>", "<IBSCBS><cIndOp>050101</cIndOp></IBSCBS></infDPS>");
        assertValor("-40.00", NfseXmlReader.read(xml).ibsCbs().exclusoesReducoesBase());
        assertTrue(html(xml).contains("<div class=\"val\">R$ 40,00</div>"));
        assertFalse(html(xml).contains("-40,00"));
    }

    // ---- informacoes complementares ----

    @Test
    void informacaoDoMunicipioEFilhaDeInfNfse() throws Exception {
        String xml = exemplo().replace("<DPS ", "<xOutInf>Nota do municipio</xOutInf><DPS ");
        assertEquals("Inf. A. T. Mun.: Nota do municipio", NfseXmlReader.read(xml).informacoesComplementares());
    }

    @Test
    void juntaAsInscricoesDeTodasAsUnidadesDoImovel() throws Exception {
        String xml = exemplo().replace("</infDPS>", "<IBSCBS><imovel><cMun>3550308</cMun>"
            + "<gUnidImob><inscImobFisc>111</inscImobFisc></gUnidImob>"
            + "<gUnidImob><cCIB>1234567A</cCIB></gUnidImob>"
            + "<gUnidImob><inscImobFisc>333</inscImobFisc></gUnidImob></imovel></IBSCBS></infDPS>");
        assertEquals("Insc. Imob.: 111, 333", NfseXmlReader.read(xml).informacoesComplementares());
    }
}
