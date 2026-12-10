import br.com.multitec.utils.http.HttpRequest
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import multitec.swing.core.MultitecRootPanel
import multitec.swing.core.dialogs.ErrorDialog
import multitec.swing.request.WorkerSupplier
import sam.swing.core.window.PanelCadastro

import javax.swing.*
import javax.swing.table.TableModel
import java.awt.*
import java.awt.event.ActionListener
import java.util.List

public class Script extends sam.swing.ScriptBase {

    private static final String NOME_BOTAO = "btnEnviarSelecionadosEmail"

    // Tamanho do botão "Enviar Selecionados por Email" (em pixels)
    private static final int LARGURA_BOTAO = 230
    private static final int ALTURA_BOTAO = 25

    MultitecRootPanel tarefa

    @Override
    public void execute(MultitecRootPanel tarefa) {
        this.tarefa = tarefa
        // Espera a tela terminar de montar antes de mexer nos componentes
        SwingUtilities.invokeLater({ adicionarBotao(tarefa) } as Runnable)
    }

    @Override
    public void preSalvar(boolean salvo) {
    }

    @Override
    public void posSalvar(Long id) {
    }

    // ------------------------------------------------------------------
    // Criação do botão
    // ------------------------------------------------------------------
    private void adicionarBotao(MultitecRootPanel tarefa) {
        def listaDoCadastro = ((PanelCadastro) tarefa).panelListarCadastro.get()
        Container raiz = (Container) listaDoCadastro

        // Evita adicionar o botão duas vezes
        if (buscarComponente(raiz, { it instanceof JComponent && it.name == NOME_BOTAO }) != null) return

        JButton btnExcluir = (JButton) buscarComponente(raiz, {
            it instanceof JButton && it.text != null && it.text.trim().equalsIgnoreCase("Excluir selecionados")
        })
        if (btnExcluir == null) {
            JOptionPane.showMessageDialog(raiz, "Botão 'Excluir selecionados' não encontrado.")
            return
        }

        JButton btn = new JButton("Enviar Selecionados por Email")
        btn.name = NOME_BOTAO

        // Fixa o tamanho (preferred/min/max para o layout respeitar)
        Dimension tamanho = new Dimension(LARGURA_BOTAO, ALTURA_BOTAO)
        btn.preferredSize = tamanho
        btn.minimumSize = tamanho
        btn.maximumSize = tamanho
        btn.addActionListener({ enviarSelecionadosPorEmail(raiz) } as ActionListener)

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
                JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0))
                pnl.opaque = false
                pnl.add(btn)
                barra.add(pnl, BorderLayout.WEST)
            } else if (oeste instanceof Container) {
                ((Container) oeste).add(btn, 0)
            }
        } else {
            barra.add(btn, 0)
        }

        barra.revalidate()
        barra.repaint()
    }

    // ------------------------------------------------------------------
    // Ação do botão
    // ------------------------------------------------------------------
    private void enviarSelecionadosPorEmail(Container raiz) {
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
            JOptionPane.showMessageDialog(raiz, "Nenhum registro selecionado.", "Enviar por email", JOptionPane.WARNING_MESSAGE)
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

        if (exibirQuestao("Deseja enviar os documentos selecionados por email?")) {
            enviarDocumentos(ids)
        }
    }

    // Envia as cotações por email através do relatório Cbb11_Imprimir_Cotacao
    // Roda em segundo plano mostrando a janela "Enviando..."
    private void enviarDocumentos(List<Long> ids) {
        try {
            WorkerSupplier.create(tarefa.getWindow(), {
                return gerarRelatorioEnvio(ids)
            })
                    .initialText("Enviando cotações por email")
                    .dialogVisible(true)
                    .success({ resultado ->
                        exibirInformacao("Cotações enviadas com sucesso.")
                    })
                    .start()
        } catch (Exception err) {
            ErrorDialog.defaultCatch(tarefa.getWindow(), err)
        }
    }

    private byte[] gerarRelatorioEnvio(List<Long> ids) {
        String json = "{\"nome\":\"Profer.relatorios.cbb.Cbb11_Imprimir_Cotacao\",\"filtros\":{\"cbb11s\":" + ids + "}}"

        ObjectMapper mapper = new ObjectMapper()
        JsonNode obj = mapper.readTree(json)
        return HttpRequest.create().controllerEndPoint("relatorio").methodEndPoint("gerarRelatorio").parseBody(obj).post().getResponseBody()
    }

    // Checkbox do SpreadModel vem como Integer (1 = marcado)
    private boolean estaMarcado(Object valor) {
        if (valor == null) return false
        if (valor instanceof Boolean) return ((Boolean) valor).booleanValue()
        if (valor instanceof Number) return ((Number) valor).intValue() != 0
        String s = valor.toString().trim()
        return s.equalsIgnoreCase("true") || s.equals("1") || s.equalsIgnoreCase("S")
    }

    // Pega o objeto da linha via SpreadModel.getItens() e extrai o ID
    private Long extrairId(TableModel model, int row) {
        Object obj = obterItem(model, row)
        if (obj == null) return null

        if (obj instanceof Map) {
            Map mapa = (Map) obj
            // Procura a chave "cbb11id" e, se não houver, a chave "id" (sem diferenciar maiúsculas)
            for (String chave : ["cbb11id", "id"]) {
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