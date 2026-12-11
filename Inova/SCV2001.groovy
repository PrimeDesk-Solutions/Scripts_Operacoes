/*
    1. Altera a posição das colunas da spread dos itens
    2. Insere botão para imprimir documentos
 */

import br.com.multitec.utils.UiSqlColumn
import br.com.multitec.utils.ValidacaoException
import br.com.multitec.utils.collections.TableMap
import br.com.multitec.utils.http.HttpRequest
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import multitec.swing.components.MCheckBox
import multitec.swing.components.spread.MSpread
import multitec.swing.components.textfields.MTextArea
import multitec.swing.core.MultitecRootPanel
import multitec.swing.core.dialogs.ErrorDialog
import multitec.swing.core.dialogs.Messages
import multitec.swing.request.WorkerRequest
import multitec.swing.request.WorkerRunnable
import multitec.swing.request.WorkerSupplier
import org.apache.commons.collections.functors.ExceptionPredicate
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.printing.PDFPageable
import sam.model.entities.ab.Abm01
import sam.model.entities.da.Daa01
import sam.model.entities.ea.Eaa01
import sam.model.entities.ea.Eaa0103
import sam.model.entities.ea.Eaa0107
import sam.swing.core.window.PanelCadastro
import sam.swing.core.window.PanelListarCadastro
import sam.swing.tarefas.scv.SCV2001
import sam.swing.tarefas.scv.SCV2002
import sam.swing.tarefas.srf.SRF1001
import javax.print.DocFlavor
import javax.print.PrintService
import javax.print.PrintServiceLookup
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JOptionPane
import javax.swing.JPanel
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionListener
import java.awt.event.ActionEvent
import java.awt.event.FocusEvent
import java.awt.event.FocusListener
import java.awt.print.PrinterJob
import javax.swing.*;
import multitec.swing.components.autocomplete.MNavigation
import java.nio.file.Files
import java.nio.file.Paths
import java.awt.Desktop
import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
public class Script extends sam.swing.ScriptBase{
    MultitecRootPanel tarefa;
    public Runnable windowLoadOriginal;
    PanelListarCadastro listaDoCadastro;
    Integer countInconsistencia = 0;
    boolean documentoAprovado = false;
    String dialogObservacao = null;
    Integer countMsgPrecoMaxDolar = 0;
    Integer countMsgPrecoMaxReal = 0;
    Integer countMsgLoteMin = 0;
    Integer countMsgEstoqueMax = 0;

    @Override
    public void execute(MultitecRootPanel tarefa) {
        this.tarefa = tarefa;
        listaDoCadastro = ((PanelCadastro)tarefa).panelListarCadastro.get();
        this.windowLoadOriginal = tarefa.windowLoad ;
        tarefa.windowLoad = {novoWindowLoad()};

        adicionaBotaoImprimirDocumento();
        adicionarEventoPCD();
        reordenarColunasPorUsuario();
        criarBotaoAprovarDoc()
        criarBotao("Ordenar Campos", {reordenarColunasPorUsuario()})
    }
    protected void novoWindowLoad(){
        this.windowLoadOriginal.run();

        def ctrAbb01ent = getComponente("ctrAbb01ent");

        ctrAbb01ent.f4Columns = () -> {
            java.util.List<UiSqlColumn> uiSqlColumn = new ArrayList<>();
            UiSqlColumn abe01codigo = new UiSqlColumn("abe01codigo", "abe01codigo", "Código", 10);
            UiSqlColumn abe01nome = new UiSqlColumn("abe01nome", "abe01nome", "Nome", 60);
            UiSqlColumn abe01complem = new UiSqlColumn("abe01complem", "abe01complem", "Endereço", 60);
            UiSqlColumn abe01na = new UiSqlColumn("abe01na", "abe01na", "Nome Abreviado", 40);
            UiSqlColumn abe01ni = new UiSqlColumn("abe01ni", "abe01ni", "Número da Inscrição", 60);
            uiSqlColumn.addAll(Arrays.asList(abe01codigo, abe01nome, abe01complem, abe01na, abe01ni));
            return uiSqlColumn;
        };
    }
    private void adicionarEventoPCD(){
        MNavigation nvgAbd01codigo = getComponente("nvgAbd01codigo");
        String user = obterUsuarioLogado().getAab10user().toUpperCase();

        nvgAbd01codigo.addFocusListener(new FocusListener() {
            @Override
            void focusGained(FocusEvent e) {

            }

            @Override
            void focusLost(FocusEvent e) {
                if(nvgAbd01codigo.getValue() != null){
                    if(user == "DAIANA" || user == "MASTER2") reordenarColunasCompra();
                }
            }
        })
    }
    private void reordenarColunasPorUsuario(){
        String user = obterUsuarioLogado().getAab10user().toUpperCase();
        if(user == "DAIANA" || user == "MASTER2") reordenarColunasCompra();
    }

    private void reordenarColunasCompra(){
        MSpread sprEaa0103s = getComponente("sprEaa0103s")
        sprEaa0103s.getColumnIndex("eaa0103seq") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103seq"), 0) : null;
        sprEaa0103s.getColumnIndex("eaa0103umComl.aam06codigo") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103umComl.aam06codigo"), 1) : null;
        sprEaa0103s.getColumnIndex("eaa0103item.abm01tipo") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103item.abm01tipo"), 2) : null;
        sprEaa0103s.getColumnIndex("eaa0103item.abm01codigo") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103item.abm01codigo"), 3) : null;
        sprEaa0103s.getColumnIndex("eaa0103complem") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103complem"), 4) : null;
        sprEaa0103s.getColumnIndex("eaa0103qtComl") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103qtComl"), 5) : null;
        sprEaa0103s.getColumnIndex("eaa0103unit") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103unit"), 6) : null;
        sprEaa0103s.getColumnIndex("eaa0103total") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103total"), 7) : null;
        sprEaa0103s.getColumnIndex("eaa0103totDoc") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103totDoc"), 8) : null;
        sprEaa0103s.getColumnIndex("eaa0103dtEntrega") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103dtEntrega"), 9) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.aliq_ipi") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.aliq_ipi"), 10) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.aliq_icms") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.aliq_icms"), 11) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.unit_convertido") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.unit_convertido"), 12) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.total_convertido") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.total_convertido"), 13) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.frete_dest") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.frete_dest"), 14) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.frete_dolar") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.frete_dolar"), 15) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.imposto_importacao") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.imposto_importacao"), 16) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.desconto") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.desconto"), 17) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.seguro") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.seguro"), 18) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.tx_financ") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.tx_financ"), 19) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.aliq_pis") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.aliq_pis"), 20) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.aliq_cofins") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.aliq_cofins"), 21) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.siscomex_valor") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.siscomex_valor"), 22) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.outras_despesas") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.outras_despesas"), 23) : null;
        sprEaa0103s.getColumnIndex("eaa0103json.cotacao_dolar") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103json.cotacao_dolar"), 24) : null;
        sprEaa0103s.getColumnIndex("eaa0103ncm.abg01codigo") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103ncm.abg01codigo"), 25) : null;
        sprEaa0103s.getColumnIndex("eaa0103ncm.abg01descr") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103ncm.abg01descr"), 26) : null;
        sprEaa0103s.getColumnIndex("eaa0103item.abm01reduzido") != -1 ? sprEaa0103s.moveColumn(sprEaa0103s.getColumnIndex("eaa0103item.abm01reduzido"), 27) : null;
    }

    private void adicionaBotaoImprimirDocumento(){
        JPanel panel7 = getComponente("panel7");
        def tela = tarefa.getWindow();
        tela.setBounds((int) tela.getBounds().x, (int) tela.getBounds().y, (int) tela.getBounds().width, (int) tela.getBounds().height + 40);

        def btnImprimir = new JButton();
        btnImprimir.setText("Visualizar");

        // X    Y    W  H
        btnImprimir.setBounds(0, 100, 160, 20);
        panel7.add(btnImprimir);

        panel7.setLayout(null);

        panel7.revalidate();
        panel7.repaint();

        btnImprimir.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                btnImprimirPressed();
            }
        });
    }
    private void btnImprimirPressed() {
        try {
            salvarPDF();
        } catch (Exception err) {
            ErrorDialog.defaultCatch(this.tarefa.getWindow(), err);
        }
    }
    void salvarPDF() {
        try {
            def txtAbb01num = getComponente("txtAbb01num");
            Integer numDoc = txtAbb01num.getValue()
            def empresa = obterEmpresaAtiva().aac10na
            Eaa01 eaa01 = (Eaa01)  ((SCV2001) tarefa).registro;
            MNavigation nvgAbd01codigo = getComponente("nvgAbd01codigo");
            String codPCD = nvgAbd01codigo.getValue();

            if(eaa01 == null || eaa01.eaa01id == null) interromper("Antes de visualizar é necessário salvar o documento.");

            Long idDocumento = eaa01.eaa01id;

            byte[] pdfBytes = buscarDadosRelatorio(idDocumento, codPCD)

            String caminhoArquivo = System.getProperty("user.home") + "/Downloads/"+empresa+"-"+numDoc+".pdf"

            Files.write(Paths.get(caminhoArquivo), pdfBytes)
            File pdfFile = new File(caminhoArquivo);

            abrirPastaArquivo(pdfFile)

        } catch (IOException e) {
            e.printStackTrace()
        }
    }

    private byte[] buscarDadosRelatorio(Long idDocumento, String codPCD) {
        String caminhoRelatorio = buscarCaminhoRelatorio(codPCD);
        String json = "{\"nome\":\""+caminhoRelatorio+"\",\"filtros\":{\"eaa01id\":"+idDocumento+"}}"

        ObjectMapper mapper = new ObjectMapper();
        JsonNode obj = mapper.readTree(json);
        def result =  HttpRequest.create().controllerEndPoint("relatorio").methodEndPoint("gerarRelatorio").parseBody(obj).post().getResponseBody()

        return result
    }

    private String buscarCaminhoRelatorio(String codPCD){
        String sql = "SELECT abd01camposCustom ->> 'diretorio_impressao' AS diretorio FROM abd01 WHERE abd01codigo = '" + codPCD + "'";

        TableMap tmTipoDoc = executarConsulta(sql)[0];

        if(tmTipoDoc == null || tmTipoDoc.size() == 0) throw new ValidacaoException("Não foi encontrado relatório de impressão no PCD " + codPCD + ".");

        return tmTipoDoc.getString("diretorio");
    }

    private static void abrirPastaArquivo(File pdfFile) {
        try {
            Desktop.getDesktop().open(pdfFile);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    @Override
    public void preSalvar(boolean salvo) {
        countMsgPrecoMaxDolar = 0;
        countMsgPrecoMaxReal = 0;
        countMsgLoteMin = 0;
        countMsgEstoqueMax = 0;

        Eaa01 eaa01 = (Eaa01) ((MultitecRootPanel) tarefa).registro;

        verificarItensDoc(eaa01);
        if(countMsgPrecoMaxDolar > 0 || countMsgPrecoMaxReal > 0 || countMsgLoteMin > 0 || countMsgEstoqueMax > 0){
            String mensagem = "Há as seguintes inconsistências no documento:\n" +
                    "Preço Máximo Dolar: " + countMsgPrecoMaxDolar + "\n"+
                    "Preço Máximo Real: " + countMsgPrecoMaxReal + "\n"+
                    "Lote Mínimo: " + countMsgLoteMin + "\n"+
                    "Estoque Máximo: " + countMsgEstoqueMax + "\n"+
                    "O pedido será bloqueado."

            exibirInformacao(mensagem)
        }
    }

    private void verificarItensDoc(Eaa01 eaa01){
        try {
            MNavigation nvgAbd01codigo = getComponente("nvgAbd01codigo");
            String codPCD = nvgAbd01codigo.getValue();
            Integer abd01aplic = buscarAplicacaoPCD(codPCD);
            MSpread sprEaa0103s = getComponente("sprEaa0103s");

            // Remove de uma vez as inconsistências do script ainda não justificadas,
            // para que a validação abaixo regrave uma linha por item.
            limparInconsistenciasScript();

            for(Eaa0103 eaa0103 in sprEaa0103s.getValue()){
                if(abd01aplic == 0){
                    Abm01 abm01 = eaa0103.eaa0103item;
                    Long idItem = abm01.abm01id;
                    TableMap jsonAbm0101 = buscarCamposLivresItem(idItem);
                    BigDecimal precoMaxReal = jsonAbm0101.getTableMap("abm0101json").getBigDecimal_Zero("preco_max_real")
                    BigDecimal precoMaxDolar = jsonAbm0101.getTableMap("abm0101json").getBigDecimal_Zero("preco_max_dolar")
                    BigDecimal loteMin = jsonAbm0101.getTableMap("abm0101json").getBigDecimal_Zero("lote_min");
                    BigDecimal estqMax = jsonAbm0101.getBigDecimal_Zero("abm0101estMax");

                    if (precoMaxReal> 0 && eaa01.eaa01moeda == null) {
                        if (eaa0103.eaa0103unit > precoMaxReal) {
                            String msg = "O unitário do item " + abm01.abm01codigo + " " + abm01.abm01descr + " excedeu o limite de preço unitário real permitido que é: " + precoMaxReal;
                            countMsgPrecoMaxReal++;
                            gravarInconsitencia(eaa01, msg, "Script Unit. Real", 1);
                        }
                    }

                    if (eaa01.eaa01moeda != null && eaa01.eaa01moeda.aag10codigo == "01") {
                        if ( precoMaxDolar > 0 && eaa0103.eaa0103unit > precoMaxDolar) {
                            String msg = "O unitario do item " + abm01.abm01codigo + " " + abm01.abm01descr + " excedeu o limite de preço unitario dolar permitido que é: " + precoMaxDolar;
                            countMsgPrecoMaxDolar++;
                            gravarInconsitencia(eaa01, msg, "Script Unit Dólar", 1);
                        }
                    }
                    if (eaa0103.eaa0103qtUso.compareTo(loteMin) < 0) {
                        String msg = "O item " + abm01.abm01codigo + " " + abm01.abm01descr + " não atingiu o lote mínimo de compra."
                        countMsgLoteMin++;
                        gravarInconsitencia(eaa01, msg, "Script Lote Min", 1);
                    }

                    BigDecimal saldoAtual = buscarSaldoAtualItem(abm01.abm01id);
                    BigDecimal qtdPedido = eaa0103.eaa0103qtComl;
                    BigDecimal saldoLiquido = (saldoAtual + qtdPedido) - estqMax;
                    BigDecimal novaQtd = saldoAtual + qtdPedido;

                    if (estqMax != 0 && novaQtd.compareTo(estqMax) > 0) {
                        countMsgEstoqueMax++
                        String msg = "Item - " + eaa0103.eaa0103seq + " " + abm01.abm01codigo + "\n";
                        msg += " A quantidade solicitada + Saldo do estoque não pode ser maior que o estoque máximo\n";
                        msg += " Estoque Máximo: " + estqMax + "\n";
                        msg += " Qtd Solicitada: " + qtdPedido + "\n";
                        msg += " Saldo Estoque: " + saldoAtual + "\n";
                        msg += " Total Excedido: " + saldoLiquido + "\n";

                        gravarInconsitencia(eaa01, msg, "Pré-Gravar Est. Max", 1);
                    }
                }
            }

            // Recalcula a cada gravação, a partir do que ficou na spread
            // (inconsistências novas + as já justificadas que foram mantidas).
            MSpread sprEaa0107s = getComponente("sprEaa0107s");
            sprEaa0107s.refreshAll();
            countInconsistencia = sprEaa0107s.getValue().size();

            // Bloqueia se restar qualquer inconsistência sem justificativa (de qualquer origem);
            // caso contrário, desbloqueia para atualizar o componente da tela.
            boolean temPendente = sprEaa0107s.getValue().any { Eaa0107 inc -> inc.eaa0107justificativa == null };
            bloquearDesbloquearDocumento(eaa01, temPendente ? 1 : 0);
        } catch (Exception e){
            interromper("Falha ao verificar inconsistências do documento: " + e.getMessage())
        }
    }

    private Integer buscarAplicacaoPCD(String codPCD){
        try{
            String sql = "SELECT abd01aplic FROM abd01 WHERE abd01codigo = '" + codPCD + "'";

            TableMap tmPCD = executarConsulta(sql)[0];

            return tmPCD.getInteger("abd01aplic");
        } catch (Exception e) {
            throw new ValidacaoException("Falha ao buscar informações do PCD: " + e.getMessage() )
        }
    }

    private TableMap buscarCamposLivresItem(Long idItem){
        try {
            TableMap jsonAbm0101 = new TableMap();

            String sql = "SELECT abm0101json, abm0101estMax FROM abm0101 WHERE abm0101item = " + idItem + " AND abm0101empresa = " + obterEmpresaAtiva().getAac10id();

            TableMap jsonItem = executarConsulta(sql)[0];

            jsonAbm0101.putAll(jsonItem);

            return jsonAbm0101;
        } catch (Exception e){
            throw new ValidacaoException(e.getMessage())
        }
    }

    private void gravarInconsitencia(Eaa01 eaa01, String msg, String identificador, Integer bloquear) {
        try {
            MSpread sprEaa0107s = getComponente("sprEaa0107s");

            Eaa0107 eaa0107 = criarInconsistencia(msg, identificador);

            sprEaa0107s.addRow(eaa0107);
            bloquearDesbloquearDocumento(eaa01, bloquear);
        } catch (Exception e) {
            throw new ValidacaoException(e.getMessage())
        }

    }
    private void limparInconsistenciasScript(){
        try{
            MSpread sprEaa0107s = getComponente("sprEaa0107s");
            def ids =["Script Unit. Real", "Script Unit Dólar", "Script Lote Min", "Pré-Gravar Est. Max"];

            // Percorre de trás para frente para não pular linhas ao remover
            for (int i = sprEaa0107s.getValue().size() - 1; i >= 0; i--) {
                Eaa0107 inc = sprEaa0107s.get(i);
                String ident = inc.eaa0107ident;
                if (inc.eaa0107justificativa == null && ident != null && ids.any { ident.contains(it) }) {
                    sprEaa0107s.removeRow(i);
                }
            }
        } catch (Exception e){
            throw new ValidacaoException("Falha ao limpar inconsistências do script: " + e.getMessage())
        }
    }

    private Eaa0107 criarInconsistencia(String msg, String identificador){
        Eaa0107 eaa0107 = new Eaa0107();
        eaa0107.eaa0107msg = msg;
        eaa0107.eaa0107user = obterUsuarioLogado();
        eaa0107.eaa0107data = null
        eaa0107.eaa0107hora = null
        eaa0107.eaa0107ident = identificador;

        return eaa0107;
    }

    private BigDecimal buscarSaldoAtualItem(Long idItem){
        try {
            String sql = "SELECT COALESCE(SUM(bcc02qt), 0.00) AS saldo FROM bcc02 WHERE bcc02item = " + idItem;

            TableMap tmSaldo = executarConsulta(sql)[0];

            return tmSaldo.getBigDecimal_Zero("saldo")
        } catch (Exception e) {
            throw new ValidacaoException("Falha ao buscar saldo do item " + e.getMessage());
        }

    }

    private void bloquearDesbloquearDocumento(Eaa01 eaa01, Integer bloquear){
        MCheckBox chkEaa01bloqueado = getComponente("chkEaa01bloqueado");
        chkEaa01bloqueado.setValue(bloquear);
    }

    private void verificarInconsistenciasDocumento(Long id){
        try {
            Integer numDocSalvo = buscarNumDocSalvo(id);
            String mensagem = countInconsistencia > 0 ? "Documento " + numDocSalvo + " salvo com inconsistência." : "Documento " + numDocSalvo + " salvo com sucesso.";;
            exibirMensagemAoGravar(mensagem);
        } catch (Exception e) {
            interromper("Falha ao verificar inconsistências documento: " + e.getMessage())
        }
    }

    private Integer buscarNumDocSalvo(Long idDoc){
        try {
            TableMap doc = executarConsulta(" SELECT abb01num FROM Eaa01 " +
                    " INNER JOIN Abb01 ON abb01id = eaa01central " +
                    " WHERE eaa01id = " + idDoc + " " +
                    obterWherePadrao("Eaa01"));

            return doc.getInteger("abb01num");
        } catch (Exception e) {
            throw new ValidacaoException("Não foi possível buscar o número do documento salvo: " + e.getMessage());
        }
    }
    private void exibirMensagemAoGravar(String mensagem){
        try {
            Messages.create(listaDoCadastro.getWindow()).text(mensagem).autoCloseAfter(5000).success();
        } catch (Exception e) {
            throw new ValidacaoException("Erro ao exibir mensagem de gravação: " + e.getMessage());
        }
    }
    private void criarBotaoAprovarDoc(){
        JPanel panel7 = getComponente("panel7");

        JButton btnAprovar = new JButton();
        btnAprovar.setBounds(170, 100, 150, 20);
        btnAprovar.setText("Aprovar");
        btnAprovar.addActionListener(e -> btnAprovarPressed());
        panel7.add(btnAprovar);
    }

    private void btnAprovarPressed(){
        String tarefaOrigem    = "SCV3001";
        String descrTarefa     = "Pedidos";
        String operacaoValidar = "Aprovação do Pedido";
        String nomeValidador   = obterUsuarioLogado().getAab10user().toUpperCase();
        Eaa01 eaa01 = (Eaa01) ((MultitecRootPanel) tarefa).registro;
        String user = obterUsuarioLogado().getAab10user().toUpperCase();

        if(eaa01 == null || eaa01.eaa01id == null)
            interromper("Necessário salvar o documento antes de aprovar.");

        if(user != "CAROL" && user != "GUILHERME" && user != "MASTER2" && user != "MASTER")
            interromper("O usuário logado não tem permissão para aprovar documentos");

        TableMap tmAprovado = verificarDocumentoJaAprovado(eaa01.eaa01central.abb01id);

        if(tmAprovado != null && tmAprovado.size() > 0) interromper("Documento já aprovado, não é permitido aprovar novamente.")

        documentoAprovado = false;

        JDialog dlg = montarDialogValidacao(tarefaOrigem, descrTarefa, operacaoValidar, nomeValidador);
        dlg.setVisible(true); // modal: bloqueia até fechar

        if (documentoAprovado) {
            aprovarDocumento(dialogObservacao, eaa01);
        }
    }

    private JDialog montarDialogValidacao(String tarefaOrigem, String descrTarefa,
                                          String operacaoValidar, String nomeValidador){
        def owner = tarefa.getWindow();
        JDialog dlg = new JDialog(owner, "CAS0155 - Validar Operações", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 1;

        // --- Origem ---
        gc.gridy = 0;
        content.add(montarPainelOrigem(tarefaOrigem, descrTarefa), gc);

        // --- Operação a Validar ---
        JPanel pnlOperacao = new JPanel(new BorderLayout());
        pnlOperacao.setBorder(new TitledBorder("Operação a Validar"));
        JTextArea txtOperacao = new JTextArea(operacaoValidar, 6, 40);
        txtOperacao.setEditable(false);
        txtOperacao.setLineWrap(true);
        txtOperacao.setWrapStyleWord(true);
        txtOperacao.setBackground(UIManager.getColor("TextField.background"));
        pnlOperacao.add(new JScrollPane(txtOperacao), BorderLayout.CENTER);

        gc.gridy = 1; gc.fill = GridBagConstraints.BOTH; gc.weighty = 1;
        content.add(pnlOperacao, gc);
        gc.weighty = 0; gc.fill = GridBagConstraints.HORIZONTAL;

        // --- Observação ---
        gc.gridy = 2;
        content.add(new JLabel("Observação do Usuário Validador"), gc);
        JTextField txtObservacao = new JTextField();
        gc.gridy = 3;
        content.add(txtObservacao, gc);

        // --- Usuário Validador ---
        JTextField txtNome = new JTextField(nomeValidador, 12);
        JPasswordField txtSenha = new JPasswordField(12);
        JButton btnOk = new JButton("OK");
        JButton btnCancelar = new JButton("Cancelar");

        gc.gridy = 4;
        content.add(montarPainelUsuario(txtNome, txtSenha, btnOk, btnCancelar), gc);

        dlg.setContentPane(content);

        configurarAcoesDialog(dlg, txtNome, txtSenha, txtObservacao, btnOk, btnCancelar);

        dlg.pack();
        dlg.setLocationRelativeTo(owner);
        return dlg;
    }

    private JPanel montarPainelOrigem(String tarefaOrigem, String descrTarefa){
        JPanel pnlOrigem = new JPanel(new GridBagLayout());
        pnlOrigem.setBorder(new TitledBorder("Origem"));
        GridBagConstraints go = new GridBagConstraints();
        go.insets = new Insets(2, 4, 2, 4); go.gridy = 0;

        go.gridx = 0; go.weightx = 0;
        pnlOrigem.add(new JLabel("Tarefa"), go);
        JTextField txtTarefa = new JTextField(tarefaOrigem, 8);
        txtTarefa.setEditable(false);
        go.gridx = 1;
        pnlOrigem.add(txtTarefa, go);
        JTextField txtDescTarefa = new JTextField(descrTarefa);
        txtDescTarefa.setEditable(false);
        go.gridx = 2; go.weightx = 1;
        pnlOrigem.add(txtDescTarefa, go);

        return pnlOrigem;
    }

    private JPanel montarPainelUsuario(JTextField txtNome, JPasswordField txtSenha,
                                       JButton btnOk, JButton btnCancelar){
        JPanel pnlUsuario = new JPanel(new GridBagLayout());
        pnlUsuario.setBorder(new TitledBorder("Usuário Validador"));
        GridBagConstraints gu = new GridBagConstraints();
        gu.insets = new Insets(2, 4, 2, 4); gu.anchor = GridBagConstraints.WEST;

        gu.gridx = 0; gu.gridy = 0;
        pnlUsuario.add(new JLabel("Nome"), gu);
        gu.gridx = 1; gu.fill = GridBagConstraints.HORIZONTAL; gu.weightx = 0.4;
        pnlUsuario.add(txtNome, gu);

        gu.gridx = 0; gu.gridy = 1; gu.fill = GridBagConstraints.NONE; gu.weightx = 0;
        pnlUsuario.add(new JLabel("Senha"), gu);
        gu.gridx = 1; gu.fill = GridBagConstraints.HORIZONTAL; gu.weightx = 0.4;
        pnlUsuario.add(txtSenha, gu);

        gu.gridx = 2; gu.gridy = 0; gu.weightx = 0.3; gu.insets = new Insets(2, 20, 2, 4);
        pnlUsuario.add(btnOk, gu);
        gu.gridx = 2; gu.gridy = 1;
        pnlUsuario.add(btnCancelar, gu);

        return pnlUsuario;
    }

    private void configurarAcoesDialog(JDialog dlg, JTextField txtNome, JPasswordField txtSenha,
                                       JTextField txtObservacao, JButton btnOk, JButton btnCancelar){
        btnOk.addActionListener({ ActionEvent e ->
            String nome = txtNome.getText().trim().toUpperCase();
            String senha = new String(txtSenha.getPassword());
            String hashBanco = buscarHashSenha(nome);
            if (hashBanco != null && gerarMd5(nome + senha).equalsIgnoreCase(hashBanco)) {
                documentoAprovado = true;
                dialogObservacao = txtObservacao.getText();

                dlg.dispose();
            } else {
                JOptionPane.showMessageDialog(dlg, "Usuário ou senha inválidos",
                        "Validação", JOptionPane.WARNING_MESSAGE);
                txtSenha.setText("");
                txtSenha.requestFocusInWindow();
            }
        } as ActionListener);

        btnCancelar.addActionListener({ ActionEvent e ->
            documentoAprovado = false;
            dlg.dispose();
        } as ActionListener);

        dlg.getRootPane().setDefaultButton(btnOk); // Enter confirma
        dlg.getRootPane().registerKeyboardAction(
                { ActionEvent e -> documentoAprovado = false; dlg.dispose(); } as ActionListener,
                KeyStroke.getKeyStroke("ESCAPE"),                            // Esc cancela
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private String gerarMd5(String texto){
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] h = md.digest(texto.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : h) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private String buscarHashSenha(String login){
        String sql = "SELECT aab10senha FROM aab10 WHERE UPPER(aab10user) = '" + login.toUpperCase() + "'";
        def res = executarConsulta(sql);
        if (res == null || res.size() == 0) return null;
        return res[0].getString("aab10senha");
    }

    private void aprovarDocumento(String obsAprovacao, Eaa01 eaa01){
        try{
            TableMap body = new TableMap()
            body.put("eaa01id", eaa01.eaa01id)
            body.put("obs", obsAprovacao);
            WorkerRequest.create(tarefa.getWindow())
                    .initialText("Aprovando documento")
                    .dialogVisible(true)
                    .controllerEndPoint("servlet")
                    .methodEndPoint("run")
                    .param("name", "Inova.servlet.Aprovar_Documentos")
                    .header("ignore-body-decrypt", "true")
                    .parseBody(body)
                    .success((response) -> {
                        exibirInformacao("Documento Aprovado.");
                        tarefa.getWindow().getJMenuBar().getMnuArquivo().getMniAtualizar().doClick(); // atualiza a tela
                    })
                    .post();
        }catch(Exception err){
            throw new ValidacaoException(err.getMessage());
        }
    }

    private TableMap verificarDocumentoJaAprovado(Long idCentral){
        String sql = "SELECT abb0103data " +
                " FROM abb0103 " +
                " WHERE abb0103central = " + idCentral +
                " AND abb0103data IS NOT NULL"

        TableMap tmAprovado = executarConsulta(sql)[0];

        return tmAprovado;
    }

    @Override
    public void posSalvar(Long id) {
        verificarInconsistenciasDocumento(id);
    }
}