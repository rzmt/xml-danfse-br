package br.com.xmldanfse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Item 2.2 da NT 008/2026 v1.02: o DANFSe tem pagina unica. O pior caso para a altura e a nota com
 * todos os blocos preenchidos: tomador, destinatario e intermediario com razao social em duas
 * linhas, todas as linhas do ISSQN, tributacao federal e IBS/CBS.
 */
class PaginaUnicaTest {

    private static String xml(String recurso) throws IOException {
        try (var in = PaginaUnicaTest.class.getResourceAsStream("/" + recurso)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "nfse-exemplo-ficticio.xml",
        "nfse-exemplo-ibscbs.xml",
        "nfse-exemplo-completo.xml",
        "nfse-exemplo-todos-os-blocos.xml",
        "nfse-leiaute-1.01.xml",
        "nfse-leiaute-1.02.xml"
    })
    void exemplosCabemEmUmaPagina(String recurso) throws Exception {
        byte[] pdf = DanfseGenerator.gerarPdf(xml(recurso));
        try (PDDocument doc = PDDocument.load(new ByteArrayInputStream(pdf))) {
            assertEquals(1, doc.getNumberOfPages(), recurso + " deve caber em uma pagina");
        }
    }

    @Test
    void notaComTodosOsBlocosMostraOsQuatroParticipantesEOIbsCbs() throws Exception {
        byte[] pdf = DanfseGenerator.gerarPdf(xml("nfse-exemplo-todos-os-blocos.xml"));
        try (PDDocument doc = PDDocument.load(new ByteArrayInputStream(pdf))) {
            String texto = new PDFTextStripper().getText(doc);
            assertTrue(texto.contains("EMPRESA EXEMPLO LTDA"), "prestador");
            assertTrue(texto.contains("COOPERATIVA DE TRABALHO"), "tomador");
            assertTrue(texto.contains("FUNDACAO DE APOIO"), "destinatario");
            assertTrue(texto.contains("ASSOCIACAO BRASILEIRA"), "intermediario");
            assertTrue(texto.contains("IBS / CBS") || texto.contains("IBS/CBS"), "bloco IBS/CBS");
        }
    }
}
