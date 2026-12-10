import br.com.multitec.utils.ValidacaoException
import br.com.multitec.utils.collections.TableMap
import multitec.swing.components.autocomplete.MNavigation
import multitec.swing.components.spread.MSpread
import multitec.swing.core.MultitecRootPanel
import sam.model.entities.ea.Eaa0103

import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JTabbedPane;

public class Script extends sam.swing.ScriptBase{
    @Override
    public void execute(MultitecRootPanel tarefa) {
        criarBotao("Replicar Representante (Itens)", {btnReplicarRepPressed()})
    }
    private void btnReplicarRepPressed(){
        try{
            if(!exibirQuestao("Deseja replicar o representante para os itens do documento?")) return;
            MNavigation nvgAbe01codigoRep0 = getComponente("nvgAbe01codigoRep0");
            JTabbedPane tabDocumentos = getComponente("tabDocumentos");
            def rep0 = nvgAbe01codigoRep0.getNavigationController().getValue();
            if(rep0 == null) throw new ValidacaoException("Necessário preencher o representante 0 para replicar.");
            tabDocumentos.setSelectedIndex(3);

            TableMap sprValue = new TableMap();
            sprValue.put("id_representante", rep0.getAbe01id());
            sprValue.put("cod_representante", rep0.getAbe01codigo());
            sprValue.put("nome_representante", rep0.getAbe01na());
            alterarCamposLivresItens(sprValue);
        } catch (Exception e){
            interromper(e.getMessage())
        }
    }
    private void alterarCamposLivresItens(TableMap tm){
        try {
            MSpread sprEaa0103s = getComponente("sprEaa0103s");
            if(sprEaa0103s.getValue().size() == 0) throw new ValidacaoException("Não há itens na spread.");

            for(Eaa0103 eaa0103 in sprEaa0103s.getValue()){
                TableMap jsonEaa0103 = eaa0103.eaa0103json != null ? eaa0103.eaa0103json : new TableMap();
                if(tm != null && tm.size() > 0){
                    jsonEaa0103.put("id_representante",tm.getLong("id_representante"));
                    jsonEaa0103.put("cod_representante",tm.getString("cod_representante"));
                    jsonEaa0103.put("nome_representante",tm.getString("nome_representante"));
                }

                eaa0103.setEaa0103json(jsonEaa0103);
            }

            sprEaa0103s.refreshAll();
            exibirInformacao("Itens atualizados com sucesso!")
        } catch (Exception e) {
            throw new ValidacaoException(e.getMessage())
        }
    }

    @Override
    public void preSalvar(boolean salvo) {
    }

    @Override
    public void posSalvar(Long id) {
    }
}