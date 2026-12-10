import br.com.multitec.utils.ValidacaoException
import br.com.multitec.utils.collections.TableMap
import br.com.multitec.utils.http.HttpRequest
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import multitec.swing.components.autocomplete.MNavigation
import multitec.swing.core.MultitecRootPanel
import multitec.swing.request.WorkerRequest
import sam.model.entities.ea.Eaa01
import sam.swing.tarefas.scv.SCV2002

import java.nio.file.Files
import java.nio.file.Paths;

public class Script extends sam.swing.ScriptBase{
    MultitecRootPanel tarefa
    @Override
    public void execute(MultitecRootPanel tarefa) {
        tarefa = this.tarefa;
        adicionarEventosComponentes();
    }
    private void adicionarEventosComponentes(){
        adicionarEventoBtnGravar();
    }
    private void adicionarEventoBtnGravar(){

    }
    private void btnGravarPressed(){
        try{
            TableMap body = new TableMap()
            body.put("tipo", 0)
            WorkerRequest.create(tarefa.getWindow())
                    .initialText("Enviando Email para Fornecedor")
                    .dialogVisible(true)
                    .controllerEndPoint("servlet")
                    .methodEndPoint("run")
                    .param("name", "Profer.servlet.EnviarEmail")
                    .header("ignore-body-decrypt", "true")
                    .parseBody(body)
                    .success((response) -> {
                        exibirInformacao("Email enviado com sucesso!")
                    })
                    .post();
        }catch(Exception err){
            throw new ValidacaoException(err.getMessage());
        }
    }
    void salvarPDF() {
        try {

            byte[] pdfBytes = buscarDadosRelatorio();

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

}