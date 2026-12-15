package br.com.xmldanfse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MunicipioResolverTest {

    /** O nome vindo do IBGE entra pelo cache, entao o teste percorre o caminho real sem usar a rede. */
    @Test
    void nomeVindoDoIbgeSaiNoFormatoMunicipioBarraUf() throws Exception {
        String xml;
        try (var in = getClass().getResourceAsStream("/nfse-leiaute-1.02.xml")) {
            xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        var campo = MunicipioResolver.class.getDeclaredField("CACHE");
        campo.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, String> cache = (Map<String, String>) campo.get(null);
        String antes = System.getProperty("xmldanfse.ibge");
        cache.put("3304557", "Rio de Janeiro - RJ");
        System.setProperty("xmldanfse.ibge", "true");
        try {
            String html = DanfseHtmlRenderer.render(NfseXmlReader.read(xml), "qr");
            assertTrue(html.contains("Rio de Janeiro / RJ"), "NT 008, item 2.4.5: Município / UF");
        } finally {
            cache.remove("3304557");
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
}
