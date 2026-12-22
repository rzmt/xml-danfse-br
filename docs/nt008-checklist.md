# Checklist de conformidade — NT 008/2026 v1.02 (Especificações Técnicas do DANFSe)

Fonte: [NT 008 v1.02, 14/07/2026 (PDF oficial)](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/rtc/nt-008-se-cgnfse-danfse-20260714-v1-02.pdf).
A API oficial de geração do DANFSe (`adn.nfse.gov.br/danfse`) está **suspensa desde 03/08/2026**.

A versão vigente da NT é a [1.03.01, de 15/12/2026](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/rtc/nt-008-se-cgnfse-danfse-20261215-v-1-03-01.pdf),
que corrige a fórmula do total de ajustes do ISSQN da [1.03, de 02/12/2026](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/rtc/nt-008-se-cgnfse-danfse-v1-03.pdf).
A 1.03 muda o modelo impresso. A biblioteca ainda gera o modelo da v1.02, com a correção da v1.03.01
nesse total (desde a 0.10.2); o que falta está [no fim deste documento](#nt-008-v103-o-que-falta).

Onde o leiaute 1.02 (NT 009) mudou o caminho de um campo, a tabela traz os dois. O leitor procura o do
1.02 e, se não achar, o do 1.01.

Legenda de status: ✅ implementado · 🟡 parcial · ❌ pendente

## Regras gerais

| # | Requisito (item da NT) | Status |
|---|---|---|
| G1 | Campos representam o conteúdo das TAGs XML; **não imprimir informação que não conste do XML** (2.1) | ✅ |
| G2 | Campos sem informação no XML → preencher com traço `-` (Nota 12) | ✅ |
| G3 | Conteúdo que exceda o campo → reticências `...` (2.1, notas do 2.4.5) | ✅ |
| G4 | **Página única obrigatória** (2.2) | ✅ `PaginaUnicaTest` cobre os exemplos e a nota com todos os blocos preenchidos (tomador, destinatário e intermediário com razão social em duas linhas, ISSQN completo, tributação federal e IBS/CBS). Texto que excede os limites dos campos continua podendo passar de uma página |
| G5 | A4 retrato mínimo, 210×297mm (2.2.1) | ✅ |
| G6 | Margens entre corpo impresso e borda do papel: mín 0,15cm, máx 0,20cm em cada lado (2.2.2) | ✅ moldura ocupa a página inteira; `MargensTest` mede os quatro lados e verifica que o último quadro absorve a altura de blocos suprimidos |
| G7 | Linhas divisórias dos blocos: 0,5pt; borda da página: 1pt (2.2.3) | ✅ |
| G8 | Sombreamento cinza 5% no cabeçalho, títulos de bloco e campos "Emitente da NFS-e" e "Valor Líquido da NFS-e + IBS/CBS"; demais campos fundo branco (2.2.3) | ✅ |
| G9 | **Modelo do Anexo I obrigatório** — disposição dos campos deve obedecer ao anexo (2.2.4) | ✅ |
| G10 | Tamanhos/posições do item 2.4.5 são sugestão; tamanhos MÍNIMOS de fonte do item 2.4 são obrigatórios (2.1) | ✅ |

## Fontes (2.4)

| # | Requisito | Status |
|---|---|---|
| F1 | Arial para títulos/labels; Microsoft Sans Serif para conteúdos; preto sólido K100 | ✅ Liberation Sans embutida (métrica compatível com Arial, OFL-1.1); usada também no papel da MS Sans Serif (sem clone métrico livre) |
| F2 | Títulos de blocos: 7pt **negrito CAIXA ALTA** (2.4.1) | ✅ |
| F3 | Labels de campos: 6pt negrito, Primeira Letra Maiúscula (2.4.2) | ✅ |
| F4 | Labels do bloco de identificação: 7pt negrito CAIXA ALTA (2.4.2) | ✅ |
| F5 | Conteúdo dos campos: 7pt normal (2.4.3/2.4.4) | ✅ |

## Cabeçalho (2.4.3)

| # | Requisito | Status |
|---|---|---|
| C1 | Canto esquerdo: logomarca oficial da NFS-e | ✅ |
| C2 | Centro: "DANFSe v2.0" e abaixo "Documento Auxiliar da NFS-e", negrito, 9pt Arial | ✅ |
| C3 | Canto direito: Município do emitente (`xLocEmi` + UF) 8pt; "Ambiente Gerador" (`ambGer`) e "Tipo de Ambiente" (`tpAmb`) 6pt | ✅ "Município - UF", como no desenho do Anexo I (o texto do item 2.4.5 usa barra) |
| C4 | Município do cabeçalho NÃO exibido quando item do cód. tributação nacional = 99 (2.4.5) | ✅ |
| C5 | `tpAmb=2` → "NFS-e SEM VALIDADE JURÍDICA" negrito 9pt vermelho (M100/Y100) abaixo do título | ✅ (usa tpAmb, não ambGer) |
| C6 | QR Code ≥ 1,52 × 1,52 cm, canto direito (X 17,48 / Y 1,67) | 🟡 tamanho ✅ (bitmap sem quiet zone, então o 1,52cm vale para o símbolo; `QrGeometriaTest` mede em cm). Coordenada Y ❌: o QR fica no fluxo, logo abaixo do cabeçalho, cuja altura varia com o aviso de homologação, contato e nome do município. Fixá-lo na coordenada faria o símbolo ser desenhado sobre o cabeçalho quando este cresce, sem zona de silêncio |
| C7 | URL do QR: `https://www.nfse.gov.br/ConsultaPublica/?tpc=1&chave=` + chave de acesso | ✅ |
| C8 | Abaixo do QR, em 3 linhas, 6pt: "A autenticidade desta NFS-e pode ser verificada pela leitura deste código QR ou pela consulta da chave de acesso no portal nacional da NFS-e" | ✅ |

## Blocos e campos (2.1 e 2.4.5) — caminho XML oficial

### Chave de acesso (2.1.1)
- Bloco único com 50 dígitos, `infNFSe/@Id` sem o prefixo "NFS" ✅

### Dados de identificação (2.1.2)
| Campo | XML | Status |
|---|---|---|
| Número da NFS-e | `infNFSe/nNFSe` | ✅ |
| Competência da NFS-e | `infDPS/dCompet` (DD/MM/AAAA) | ✅ |
| Data e Hora da emissão da NFS-e | `infNFSe/dhProc` (DD/MM/AAAA hh:mm:ss) | ✅ |
| Número da DPS | `infDPS/nDPS` | ✅ |
| Série da DPS | `infDPS/serie` | ✅ |
| Data e Hora da emissão da DPS | `infDPS/dhEmi` | ✅ |
| Emitente da NFS-e | `infDPS/tpEmit` (1=Prestador, 2=Tomador, 3=Intermediário) | ✅ |
| Situação da NFS-e | `infNFSe/cStat` | ✅ descrições de `TStat` (100, 102, 103, 107) |
| Finalidade | 1.02: `infDPS/finNFSe`; 1.01: `infDPS/IBSCBS/finNFSe` (`-` quando ausente) | ✅ descrição de `TSRTCFinNFSe` (0 = NFS-e regular) |

### Prestador/Fornecedor (2.1.3) — `infDPS/prest`
Quando o próprio prestador emite (`tpEmit` = 1), nome e endereço vêm de `infNFSe/emit`, porque a DPS costuma
trazer só o documento. Quando emite o tomador ou o intermediário, vale só `infDPS/prest` ✅

CNPJ/CPF/NIF ✅ · Inscrição Municipal ✅ · Telefone ✅ · Nome ✅ · Município/UF ✅ · Código IBGE/CEP ✅ · Endereço* ✅ · Email* ✅ · Simples Nacional (`opSimpNac`) ✅ · Regime de Apuração SN (`regApTribSN`) ✅

### Tomador/Adquirente (2.1.4) — `infDPS/toma`
Mesmos campos (sem SN) ✅ · Ausente → linha única "TOMADOR/ADQUIRENTE DA OPERAÇÃO NÃO IDENTIFICADO NA NFS-e" (Nota 2) ✅

### Destinatário da Operação (2.1.5) — 1.02: `infDPS/dest`; 1.01: `infDPS/IBSCBS/dest`
Ausente → linha única "DESTINATÁRIO DA OPERAÇÃO NÃO IDENTIFICADO NA NFS-e" ✅ · `indDest` = 0, ou mesmo documento do tomador → "O DESTINATÁRIO É O PRÓPRIO TOMADOR/ADQUIRENTE DA OPERAÇÃO" (Nota 3) ✅

### Intermediário da Operação (2.1.6) — `infDPS/interm`
Presente → bloco completo ✅ · Ausente → linha única "INTERMEDIÁRIO DA OPERAÇÃO NÃO IDENTIFICADO NA NFS-e" ✅

### Serviço Prestado (2.1.7)
| Campo | XML | Status |
|---|---|---|
| Cód. Tributação Nacional/Municipal | `cServ/cTribNac` (nn.nn.nn) + `cTribMun` | ✅ |
| Código da NBS | `cServ/cNBS` (n.nnnn.nn.nn) | ✅ |
| Local da Prestação / UF / País | `infNFSe/xLocPrestacao` + `serv/locPrest/cLocPrestacao` + `cPaisPrestacao` | ✅ UF derivada dos dois primeiros dígitos do código IBGE |
| Descrição do Cód. Trib. (SEM label): se `xTribMun` ≠ "" usa municipal senão nacional (máx 170) | `infNFSe/xTribNac`/`xTribMun` | ✅ |
| Descrição do Serviço | `cServ/xDescServ` (máx 1300) | ✅ |

### Tributação Municipal ISSQN (2.1.8) — Nota 4: sem incidência → linha única "TRIBUTAÇÃO MUNICIPAL (ISSQN) - OPERAÇÃO NÃO SUJEITA AO ISSQN"
A linha única sai quando a nota não traz `trib/tribMun` (opcional no 1.02) ✅

| Campo | XML | Status |
|---|---|---|
| Tipo de Tributação do ISSQN | `trib/tribMun/tribISSQN` (1-4) | ✅ |
| Município/UF/País de Incidência | `infNFSe/cLocIncid` + `xLocIncid` + `cPaisResult` | ✅ UF derivada do código IBGE |
| Regime Especial de Tributação** | `prest/regTrib/regEspTrib` (0-6, 9) | ✅ inclui `9 - Outros` |
| Tipo de Imunidade** | `tribMun/tpImunidade` (1-5) | ✅ |
| Suspensão da Exigibilidade** | `tribMun/exigSusp/tpSusp` | ✅ |
| Nº Processo Suspensão** | `exigSusp/nProcesso` | ✅ |
| Benefício Municipal** | `infNFSe/valores/tpBM` | ✅ descrições de `TBMISSQN` (1 a 4) |
| Cálculo do BM** | `vCalcBM` ou `vRedBCBM` | ✅ |
| Total Deduções/Reduções** | 1.01: (`vDedRed/vDR` ou `infNFSe/valores/vCalcDR`) + `infNFSe/IBSCBS/valores/vCalcReeRepRes`; 1.02: `vAjusteBC/vAjusteBCISSQN` + `infNFSe/valores/vCalcAjusteBCISSQN` (v1.03.01) | ✅ ¹ |
| Desconto Incondicionado** | `valores/vDescIncond` | ✅ |
| BC ISSQN | `infNFSe/valores/vBC` | ✅ |
| Alíquota Aplicada | `infNFSe/valores/pAliqAplic` | ✅ |
| Retenção do ISSQN | `tribMun/tpRetISSQN` | ✅ |
| ISSQN Apurado | `infNFSe/valores/vISSQN` | ✅ |

(** linha suprimível quando TODOS os campos da linha estão vazios — Nota 5)

¹ No leiaute 1.02, a v1.03.01 da NT 008 (15/12/2026) soma o ajuste informado na DPS e o calculado na NFS-e e
deixa de fora o ajuste do IBS/CBS (`vCalcAjusteBCIBSCBS`), como a base de cálculo do ISSQN do Anexo I v1.02:
`vBC = vServ - descIncond - (vAjusteBCISSQN + vCalcAjusteBCISSQN) - (vRedBCBM ou vCalcBM)`. Pela regra do
`vCalcAjusteBCISSQN` no mesmo anexo, ele só traz o ajuste por percentual e por documentos, então a soma não conta
o valor duas vezes. Até a 0.10.1, a biblioteca seguia a v1.03: o informado "ou" o calculado, mais o ajuste do
IBS/CBS. No 1.01, que a v1.03.01 não cita, continua a fórmula da v1.02, igual à base do Anexo I v1.01: `vDR` "ou"
`vCalcDR`, mais `vCalcReeRepRes`.

### Tributação Federal exceto CBS (2.1.9)
| Campo | XML / regra (v1.02!) | Status |
|---|---|---|
| IRRF | `trib/tribFed/vRetIRRF` | ✅ |
| Contribuição Previdenciária – Retida | `tribFed/vRetCP` | ✅ |
| Contribuições Sociais – Retidas | `tpRetPisCofins=1` → `vRetCSLL + vPis + vCofins`; senão → `vRetCSLL` | ✅ |
| PIS – Débito Apuração Própria*** | `tpRetPisCofins=1` → `0,00`; senão → `vPis` | ✅ |
| COFINS – Débito Apuração Própria*** | `tpRetPisCofins=1` → `0,00`; senão → `vCofins` | ✅ |
| Descrição Contrib. Sociais – Retidas | `tribFed/piscofins/tpRetPisCofins` (descrição, máx 35) | ✅ as 10 opções de `TSTipoRetPISCofins` (0 a 9) |

(*** linha impressa para competência até o fim do ano-calendário 2026 — Nota 6)

### Tributação IBS/CBS (2.1.10) — bloco condicional à presença de `IBSCBS`
CST/cClassTrib (1.02: `IBSCBS/valores/trib`; 1.01: `IBSCBS/valores/trib/gIBSCBS`) ✅ · Indicador Operação + Cód. IBGE/Município/UF Incidência ✅ · Exclusões e Reduções da BC (soma `vDescIncond+vCalcReeRepRes+vISSQN+vPis+vCofins`; no 1.02, `vCalcAjusteBCIBSCBS` no lugar de `vCalcReeRepRes`, mais `vAjusteBCIBSCBSComExt`) ✅ ² · BC após exclusões (`IBSCBS/valores/vBC`) ✅ · Reduções de alíquota (pRedAliqUF/Mun/CBS) ✅ · Alíquotas IBS UF/Mun ✅ · Alíq. efetivas + valores apurados Mun/UF ✅ · `vIBSTot` ✅ · `pCBS`/`pAliqEfetCBS`/`vCBS` ✅

² `vAjusteBCIBSCBSComExt` pode ser negativo. A soma segue a NT 008 v1.03, que manda somar todas as parcelas e
imprimir o resultado sem sinal. Na fórmula da base de cálculo (NT 009, item 2.13) esse ajuste entra com o sinal
oposto ao dos demais, então numa nota de comércio exterior o total impresso pode não fechar com a base.

### Valor Total da NFS-e (2.1.11)
| Campo | XML | Status |
|---|---|---|
| Valor da Operação/Serviço | `valores/vServPrest/vServ` | ✅ |
| Desconto Incondicionado | `vDescIncond` | ✅ |
| Desconto Condicionado | `vDescCond` | ✅ |
| Total das Retenções (ISSQN/Federais) | `infNFSe/valores/vTotalRet` | ✅ |
| Valor Líquido da NFS-e | `infNFSe/valores/vLiq` | ✅ |
| Total do IBS/CBS | `vIBSTot + vCBS` | ✅ |
| Valor Líquido da NFS-e + IBS/CBS (sombreado) | `IBSCBS/totCIBS/vTotNF` | ✅ |

### Informações Complementares (2.1.12)
União dos campos na ordem: Inf. Cont.; NFS-e Subst. (`chSubstda`, Nota 7); Doc. Ref.; Cod. Obra / Insc. Imob. (Nota 8); Cod. Evt. (Nota 9); Doc. Tec.; Núm. Ped.; Item Ped.; Inf. A. T. Mun. — separados por pipes ` | ` ✅
- `inscImobFisc` lido de `serv/obra/` e do imóvel (Nota 8): `IBSCBS/imovel/` no 1.01 e, no 1.02, de cada unidade em `IBSCBS/imovel/gUnidImob/` (até 99, unidas por vírgula) ✅
- `xOutInf` lido de `infNFSe/`; a NT e o esquema concordam nos dois leiautes ✅
- `xPed` (`serv/infoCompl/`) e `xItemPed` (`serv/infoCompl/gItemPed/`, até 99 ocorrências, unidas por vírgula) ✅
- `xInfComp` prefixado por `Inf. Cont.: `, como os demais segmentos ✅
**Obrigatório**: "Totais Aproximados dos Tributos cfe. Lei nº 12.741/2012: Federais: R$ ou % ; Estaduais: R$ ou % ; Municipais: R$ ou %" (`totTrib/vTotTrib*` ou `pTotTrib*` ou `pTotTribSN`, Nota 10) ✅

### Canhoto (2.1.13) — OPCIONAL (Nota 11)
Não implementado (permitido pela NT — bloco opcional; altura devolvida às Informações Complementares, item 2.3.3) ✅

## Outros (2.5)

| # | Requisito | Status |
|---|---|---|
| O1 | NFS-e cancelada → marca d'água diagonal "CANCELADA", ≥50pt, Arial, cinza K35 | ❌ roadmap (o XML autorizado sozinho não indica cancelamento; requer evento/flag externa) |
| O2 | NFS-e substituída → marca d'água "SUBSTITUÍDA" | ❌ roadmap |
| O3 | Limitações de impressora: reduzir apenas a altura de Informações Complementares | ✅ (n/a — PDF gerado usa margens da NT) |

## NT 008 v1.03: o que falta

A v1.03 não traz prazo de adequação. Os campos novos do Simples Nacional ainda não existem no esquema 1.02
publicado em 08/12/2026: chegam com a Release 4 da NT 009, prevista para 24/12/2026 no
[cronograma oficial](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/atualizacoes-e-implantacoes/cronograma-das-releases-da-nota-tecnica-009).

| Item da v1.03 | Status |
|---|---|
| Título "DANFSe v2.1" | ❌ |
| Prestador: "Reg. Apur. Tributária pelo SN para IBS/CBS" (`regTrib/regApIBSCBSSN`) | ❌ |
| Serviço: "Código da Atividade do Simples Nacional" (`cServ/cAtvSN`), linha suprimível | ❌ |
| Bloco "SIMPLES NACIONAL" entre IBS/CBS e Valor Total (`vReceitaBrutaSN`, `totCIBS/gTribSN`), suprimível para não optante | ❌ |
| Rótulos novos: "Total de Ajustes (Deduções/Reduções)", "Ajustes da Base de Cálculo" e "Base de Cálculo Após Ajustes" | ❌ os valores já seguem a v1.03.01 |
| Total de ajustes do ISSQN no 1.02: `vAjusteBCISSQN` + `vCalcAjusteBCISSQN`, sem o ajuste do IBS/CBS (correção da v1.03.01) | ✅ desde a 0.10.2 |
| Informações Complementares: "Inf. Obra" e "Inf. Imóvel", com CIB ou CEP na falta do código da obra | ❌ |
| Informações Complementares: abreviar primeiro o `xInfComp` e manter os demais campos por completo | ❌ hoje o corte é no fim do texto |
| "Valor Líquido da NFS-e + IBS/CBS" igual a `vLiq` quando a nota não traz IBS/CBS | ❌ hoje sai `-` |
| DANFSe Especial (Anexo II), operações 99.02 a 99.05 | ❌ |
