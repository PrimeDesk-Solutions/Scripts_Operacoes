import br.com.multitec.utils.ValidacaoException
import br.com.multitec.utils.collections.TableMap
import sam.model.entities.ab.Abe01
import br.com.multitec.utils.http.HttpRequest
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import multitec.swing.components.spread.MSpread
import multitec.swing.core.MultitecRootPanel
import multitec.swing.core.dialogs.ErrorDialog
import multitec.swing.core.utils.WindowUtils
import multitec.swing.components.textfields.MTextFieldInteger
import multitec.swing.request.WorkerSupplier
import sam.model.entities.ab.Abb01
import sam.swing.core.window.PanelCadastro
import sam.swing.tarefas.sce.SCE1503
import sam.model.entities.ea.Eaa0103;
import sam.model.entities.ba.Baa01;
import sam.model.entities.ba.Baa0101;
import sam.model.entities.ba.Baa01011;


import javax.swing.*
import javax.swing.table.TableModel
import java.awt.*
import java.awt.event.ActionEvent
import java.awt.event.ActionListener
import java.nio.file.Files
import java.util.List

public class Script extends sam.swing.ScriptBase {

    // Nome do painel que agrupa os botões (usado para não adicionar duas vezes)
    private static final String NOME_PAINEL = "pnlBotoesImpressaoPlano"

    // Tamanho dos botões da listagem (em pixels)
    private static final int LARGURA_BOTAO = 170
    private static final int ALTURA_BOTAO = 25

    // Relatórios chamados por cada botão (recebem o filtro "baa01s" com os IDs dos planos selecionados)
    private static final String REL_FICHA_OP = "Inova.relatorios.spp.SPP_Imprimir_Ficha_OP"
    private static final String REL_SMT = "Inova.relatorios.spp.SPP_Imprimir_Ficha_SMT"

    private MultitecRootPanel tarefa

    @Override
    public void execute(MultitecRootPanel tarefa) {
        this.tarefa = tarefa
        def tela = tarefa.getWindow();
        JPanel pnlConsiderar = getComponente("pnlConsiderar");

        tela.setBounds((int) tela.getBounds().x, (int) tela.getBounds().y, (int) tela.getBounds().width, (int) tela.getBounds().height + 40)
        def btnDemanda = new JButton()
        btnDemanda.setText("Demanda de Estoque")
        tarefa.add(btnDemanda)
        btnDemanda.setBounds(850, 55, 170, 30)

        btnDemanda.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                selectionButtonPressed()
            }
        })

        JButton btnReplicarEntidade = new JButton();
        btnReplicarEntidade.setText("Replicar Entidade");
        btnReplicarEntidade.setBounds(390,17, 120, 30);
        btnReplicarEntidade.addActionListener(e -> btnReplicarEntidadePressed())
        pnlConsiderar.add(btnReplicarEntidade)

        // Botões de impressão na listagem - espera a tela terminar de montar antes de mexer nos componentes
        SwingUtilities.invokeLater({ adicionarBotoes(tarefa) } as Runnable)
    }
    private void btnReplicarEntidadePressed(){
        try{
            MSpread sprBaa01011s = getComponente("sprBaa01011s");
            MSpread sprBaa0101s = getComponente("sprBaa0101s");
            Integer rowBaa0101 = sprBaa0101s.getSelectedRow();

            if(rowBaa0101 == -1)
                throw new ValidacaoException("Necessário selecionar pelo menos uma linha de produto.")

            if(sprBaa01011s.getValue().size() == 0)
                throw new ValidacaoException("Não há pedidos de vendas na aba Documentos SCV para replicar a entidade.");

            // Pega a entidade do primeiro pedido da aba Documentos SCV que tiver entidade
            Long idEntidade = null;
            for(Baa01011 baa01011 in sprBaa01011s.getValue()){
                Abe01 ent = baa01011?.baa01011itemDoc?.eaa0103doc?.eaa01central?.abb01ent;
                if(ent?.abe01id != null){
                    idEntidade = ent.abe01id;
                    break;
                }
            }

            if(idEntidade == null)
                throw new ValidacaoException("Não há entidade para ser replicada.");

            // Busca código e nome no banco para a coluna (MNavigation) exibir a entidade completa
            TableMap tmEnt = executarConsulta("SELECT abe01id, abe01codigo, abe01na FROM abe01 WHERE abe01id = " + idEntidade)[0];
            if(tmEnt == null)
                throw new ValidacaoException("Entidade de id " + idEntidade + " não encontrada.");

            Abe01 abe01 = new Abe01();
            abe01.setAbe01id(tmEnt.getLong("abe01id"));
            abe01.setAbe01codigo(tmEnt.getString("abe01codigo"));
            abe01.setAbe01na(tmEnt.getString("abe01na"));

            Baa0101 baa0101 = sprBaa0101s.get(rowBaa0101);
            baa0101.setBaa0101opEnt(abe01);
            sprBaa0101s.refreshRow(rowBaa0101);

        } catch (Exception e){
            interromper("Replicar Entidade: " + e.getMessage());
        }
    }

    private void selectionButtonPressed() {
        MTextFieldInteger txtAbb01num = getComponente("txtAbb01num")
        Integer numPlano = txtAbb01num.getValue()

        try {
            SCE1503 sce1503 = new SCE1503()
            WindowUtils.createJDialog(sce1503.getWindow(), sce1503)
            sce1503.chkNumeroPlanoProducao.setSelected(true)
            sce1503.rdoEstoqueInicialNaoConsiderar.setSelected(true)
            sce1503.txtAbb01numPpInicial.setValue(numPlano)
            sce1503.txtAbb01numPpFinal.setValue(numPlano)
            sce1503.rdoEstoqueInicialExibicao.setValue(2)
            sce1503.chkComprasSCV.setValue(1)
            sce1503.btnImportarPlanoProducao.doClick()
            sce1503.open.run()
        } catch (Exception err) {
            ErrorDialog.defaultCatch(this.tarefa.getWindow(), err)
        }
    }

    @Override
    public void preSalvar(boolean salvo) {
        try{
            MSpread sprBaa01011s = getComponente("sprBaa01011s");
            MSpread sprBaa0101s = getComponente("sprBaa0101s");

            if(sprBaa01011s.getValue().size() == 0) return;

            boolean temLinhaSemEntidade = sprBaa0101s.getValue().any { Baa0101 baa0101 -> baa0101.baa0101opEnt == null };

            if(temLinhaSemEntidade){
                if(!exibirQuestao("Existem documentos SCV vinculados a esse plano, mas há produtos sem a entidade informada. Deseja continuar mesmo assim?")){
                    throw new ValidacaoException("Preencha a entidade.")
                }
            }
        } catch (Exception e){
            interromper(e.getMessage())
        }
    }

    @Override
    public void posSalvar(Long id) {
    }

    // ------------------------------------------------------------------
    // Criação dos botões na listagem
    // ------------------------------------------------------------------
    private void adicionarBotoes(MultitecRootPanel tarefa) {
        if (!(tarefa instanceof PanelCadastro)) return

        def listaDoCadastro = ((PanelCadastro) tarefa).panelListarCadastro.get()
        Container raiz = (Container) listaDoCadastro

        // Evita adicionar os botões duas vezes
        if (buscarComponente(raiz, { it instanceof JComponent && it.name == NOME_PAINEL }) != null) return

        JButton btnExcluir = (JButton) buscarComponente(raiz, {
            it instanceof JButton && it.text != null && it.text.trim().equalsIgnoreCase("Excluir selecionados")
        })
        if (btnExcluir == null) {
            JOptionPane.showMessageDialog(raiz, "Botão 'Excluir selecionados' não encontrado.")
            return
        }

        JPanel pnlBotoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0))
        pnlBotoes.name = NOME_PAINEL
        pnlBotoes.opaque = false
        pnlBotoes.add(criarBotao("Imprimir Ficha O.P", { imprimirSelecionados(raiz, REL_FICHA_OP, "Ficha O.P") }))
        pnlBotoes.add(criarBotao("Imprimir Ficha SMT", { imprimirSelecionados(raiz, REL_SMT, "Ficha SMT") }))

        // Barra inferior = maior container acima do "Excluir selecionados" que NÃO contém a tabela
        Container barra = btnExcluir.parent
        while (barra.parent != null && barra.parent != raiz &&
                buscarComponente(barra.parent, { it instanceof JTable }) == null) {
            barra = barra.parent
        }

        if (barra.layout instanceof BorderLayout) {
            BorderLayout bl = (BorderLayout) barra.layout
            Component oeste = bl.getLayoutComponent(BorderLayout.WEST)
            if (oeste == null) {
                barra.add(pnlBotoes, BorderLayout.WEST)
            } else if (oeste instanceof Container) {
                ((Container) oeste).add(pnlBotoes, 0)
            }
        } else {
            barra.add(pnlBotoes, 0)
        }

        barra.revalidate()
        barra.repaint()
    }

    private JButton criarBotao(String texto, Closure acao) {
        JButton btn = new JButton(texto)

        // Fixa o tamanho (preferred/min/max para o layout respeitar)
        Dimension tamanho = new Dimension(LARGURA_BOTAO, ALTURA_BOTAO)
        btn.preferredSize = tamanho
        btn.minimumSize = tamanho
        btn.maximumSize = tamanho
        btn.addActionListener({ acao() } as ActionListener)
        return btn
    }

    // ------------------------------------------------------------------
    // Ação dos botões
    // ------------------------------------------------------------------
    private void imprimirSelecionados(Container raiz, String nomeRelatorio, String descricao) {
        JTable tabela = (JTable) buscarComponente(raiz, { it instanceof JTable })
        if (tabela == null) {
            JOptionPane.showMessageDialog(raiz, "Tabela não encontrada.")
            return
        }

        TableModel model = tabela.getModel()
        int colCheck = 0   // coluna da lixeira (índice do model, não muda se o usuário reordenar as colunas)

        List<Long> ids = new ArrayList<Long>()
        int qtdMarcados = 0

        for (int row = 0; row < model.getRowCount(); row++) {
            if (estaMarcado(model.getValueAt(row, colCheck))) {
                qtdMarcados++
                Long id = extrairId(model, row)
                if (id != null) {
                    ids.add(id)
                }
            }
        }

        if (qtdMarcados == 0) {
            JOptionPane.showMessageDialog(raiz, "Nenhum plano selecionado.", "Imprimir " + descricao, JOptionPane.WARNING_MESSAGE)
            return
        }

        if (ids.isEmpty()) {
            // Achou marcados, mas não conseguiu tirar o ID -> mostra o conteúdo do item
            JTextArea diag = new JTextArea(diagnosticoItem(model))
            diag.editable = false
            JScrollPane spd = new JScrollPane(diag)
            spd.preferredSize = new Dimension(700, 450)
            JOptionPane.showMessageDialog(raiz, spd, "Diagnóstico do item", JOptionPane.WARNING_MESSAGE)
            return
        }

        imprimirDocumentos(ids, nomeRelatorio, descricao)
    }

    // Gera o relatório em segundo plano mostrando a janela "Gerando..." e abre o PDF
    private void imprimirDocumentos(List<Long> ids, String nomeRelatorio, String descricao) {
        try {
            WorkerSupplier.create(tarefa.getWindow(), {
                return gerarRelatorio(ids, nomeRelatorio)
            })
                    .initialText("Gerando " + descricao)
                    .dialogVisible(true)
                    .success({ bytes ->
                        abrirPDF((byte[]) bytes, descricao)
                    })
                    .start()
        } catch (Exception err) {
            ErrorDialog.defaultCatch(tarefa.getWindow(), err)
        }
    }

    private byte[] gerarRelatorio(List<Long> ids, String nomeRelatorio) {
        String json = "{\"nome\":\"" + nomeRelatorio + "\",\"filtros\":{\"baa01s\":" + ids + "}}"

        ObjectMapper mapper = new ObjectMapper()
        JsonNode obj = mapper.readTree(json)
        return HttpRequest.create().controllerEndPoint("relatorio").methodEndPoint("gerarRelatorio").parseBody(obj).post().getResponseBody()
    }

    private void abrirPDF(byte[] bytes, String descricao) {
        try {
            if (bytes == null || bytes.length == 0) {
                exibirAtencao("Não foram encontrados dados para imprimir " + descricao + " dos planos selecionados.")
                return
            }

            File arquivo = File.createTempFile(descricao.replaceAll("[^A-Za-z0-9]", "_") + "_", ".pdf")
            arquivo.deleteOnExit()
            Files.write(arquivo.toPath(), bytes)
            Desktop.getDesktop().open(arquivo)
        } catch (Exception err) {
            ErrorDialog.defaultCatch(tarefa.getWindow(), err)
        }
    }

    // Checkbox do SpreadModel vem como Integer (1 = marcado)
    private boolean estaMarcado(Object valor) {
        if (valor == null) return false
        if (valor instanceof Boolean) return ((Boolean) valor).booleanValue()
        if (valor instanceof Number) return ((Number) valor).intValue() != 0
        String s = valor.toString().trim()
        return s.equalsIgnoreCase("true") || s.equals("1") || s.equalsIgnoreCase("S")
    }

    // Pega o objeto da linha via SpreadModel.getItens() e extrai o ID do plano
    private Long extrairId(TableModel model, int row) {
        Object obj = obterItem(model, row)
        if (obj == null) return null

        if (obj instanceof Map) {
            Map mapa = (Map) obj
            // Procura a chave "baa01id" e, se não houver, a chave "id" (sem diferenciar maiúsculas)
            for (String chave : ["baa01id", "id"]) {
                for (Object k : mapa.keySet()) {
                    if (k.toString().equalsIgnoreCase(chave) && mapa.get(k) != null) return mapa.get(k) as Long
                }
            }
            return null
        }

        // Entidade com getId()
        try { return obj.getId() as Long } catch (Exception ignored) { }
        return null
    }

    private Object obterItem(TableModel model, int row) {
        try {
            List itens = model.getItens()
            if (itens != null && row < itens.size()) return itens.get(row)
        } catch (Exception ignored) { }
        return null
    }

    // ------------------------------------------------------------------
    // Diagnóstico (aparece só se não conseguir extrair o ID)
    // ------------------------------------------------------------------
    private String diagnosticoItem(TableModel model) {
        StringBuilder sb = new StringBuilder()
        Object obj = obterItem(model, 0)
        if (obj == null) return "getItens() retornou vazio/nulo"

        sb.append("Classe do item: ").append(obj.getClass().getName()).append("\n\n")
        if (obj instanceof Map) {
            sb.append("Chaves do Map:\n")
            for (Object k : ((Map) obj).keySet()) {
                Object v = ((Map) obj).get(k)
                sb.append("  ").append(k).append(" = ").append(v)
                        .append(" (").append(v == null ? "null" : v.getClass().getSimpleName()).append(")\n")
            }
        } else {
            sb.append("toString: ").append(obj.toString()).append("\n\nMétodos get:\n")
            for (java.lang.reflect.Method m : obj.getClass().getMethods()) {
                if (m.getName().startsWith("get") && m.getParameterTypes().length == 0 && m.getDeclaringClass() != Object.class) {
                    sb.append("  ").append(m.getName()).append("() : ").append(m.getReturnType().getSimpleName()).append("\n")
                }
            }
        }
        return sb.toString()
    }

    // ------------------------------------------------------------------
    // Utilitário: busca recursiva de componentes
    // ------------------------------------------------------------------
    private Component buscarComponente(Component c, Closure<Boolean> cond) {
        if (c == null) return null
        if (cond(c)) return c
        if (c instanceof Container) {
            for (Component filho : ((Container) c).getComponents()) {
                Component r = buscarComponente(filho, cond)
                if (r != null) return r
            }
        }
        return null
    }
}
