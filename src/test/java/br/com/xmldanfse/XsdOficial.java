package br.com.xmldanfse;

import java.io.StringReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

/**
 * Valida os XMLs de exemplo contra os esquemas oficiais da NFS-e Nacional, copiados em
 * {@code src/test/resources/xsd} (origem e ajustes no LEIA-ME da pasta). Roda sem rede.
 */
final class XsdOficial {

    private static final Pattern VERSAO = Pattern.compile("<NFSe\\b[^>]*\\bversao=\"([^\"]+)\"");

    /**
     * O esquema exige a assinatura, que a biblioteca nao le. Os exemplos vem sem ela, e esta, sem
     * valor nenhum, entra so na hora de validar.
     */
    private static final String ASSINATURA = """
        <Signature xmlns="http://www.w3.org/2000/09/xmldsig#"><SignedInfo>\
        <CanonicalizationMethod Algorithm="http://www.w3.org/TR/2001/REC-xml-c14n-20010315"/>\
        <SignatureMethod Algorithm="http://www.w3.org/2001/04/xmldsig-more#rsa-sha256"/>\
        <Reference URI=""><Transforms>\
        <Transform Algorithm="http://www.w3.org/2000/09/xmldsig#enveloped-signature"/></Transforms>\
        <DigestMethod Algorithm="http://www.w3.org/2001/04/xmlenc#sha256"/><DigestValue>AAAA</DigestValue>\
        </Reference></SignedInfo><SignatureValue>AAAA</SignatureValue></Signature>""";

    private XsdOficial() {
    }

    /** Leiaute declarado no atributo {@code versao} da NFS-e. */
    static String versao(String xml) {
        Matcher m = VERSAO.matcher(xml);
        if (!m.find()) {
            throw new IllegalArgumentException("NFSe sem o atributo versao");
        }
        return m.group(1);
    }

    /** Erros de validacao no esquema do leiaute declarado no XML; vazio quando o XML e valido. */
    static List<String> erros(String xml) throws Exception {
        String versao = versao(xml);
        URL esquema = XsdOficial.class.getResource("/xsd/v" + versao + "/NFSe_v" + versao + ".xsd");
        if (esquema == null) {
            throw new IllegalArgumentException("sem esquema para o leiaute " + versao);
        }
        SchemaFactory fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "file");
        Validator validador = fabrica.newSchema(esquema).newValidator();
        List<String> erros = new ArrayList<>();
        validador.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException e) {
                erros.add(e.getMessage());
            }

            @Override
            public void error(SAXParseException e) {
                erros.add(e.getMessage());
            }

            @Override
            public void fatalError(SAXParseException e) {
                erros.add(e.getMessage());
            }
        });
        String assinado = xml.contains("<Signature") ? xml : xml.replace("</NFSe>", ASSINATURA + "</NFSe>");
        validador.validate(new StreamSource(new StringReader(assinado)));
        return erros;
    }
}
