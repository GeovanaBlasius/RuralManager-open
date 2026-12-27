/**
 * RuralManager: envio de e-mail por um Gmail comum.
 *
 * Cole este arquivo num projeto novo em https://script.google.com, rode criarSegredo() uma vez
 * e publique como "App da Web" (Executar como: eu; Quem pode acessar: Qualquer pessoa).
 * Passo a passo completo em docs/EMAIL.md.
 *
 * O script so envia se o pedido trouxer o mesmo SEGREDO, para um unico destinatario.
 * Usa MailApp, que so pede permissao para ENVIAR e-mail (nao le a sua caixa de entrada).
 */
function doPost(e) {
  try {
    var dados = JSON.parse(e.postData.contents);
    var segredo = PropertiesService.getScriptProperties().getProperty('SEGREDO');
    if (!segredo || segredo.length < 24 || dados.segredo !== segredo) {
      return responder_({ ok: false, erro: 'nao autorizado' });
    }
    var para = String(dados.para || '').trim();
    if (!/^[^\s@,;<>]+@[^\s@,;<>]+\.[^\s@,;<>]+$/.test(para)) {
      return responder_({ ok: false, erro: 'destinatario invalido' });
    }
    var assunto = String(dados.assunto || '').slice(0, 200);
    var html = String(dados.html || '');
    if (!assunto || !html || html.length > 50000) {
      return responder_({ ok: false, erro: 'assunto ou corpo invalido' });
    }
    MailApp.sendEmail({
      to: para,
      subject: assunto,
      htmlBody: html,
      body: 'Abra este e-mail num leitor que mostre HTML para ver o conteudo.',
      name: String(dados.nome || 'RuralManager').slice(0, 60)
    });
    return responder_({ ok: true });
  } catch (err) {
    return responder_({ ok: false, erro: String(err && err.message || err) });
  }
}

function responder_(objeto) {
  return ContentService.createTextOutput(JSON.stringify(objeto))
    .setMimeType(ContentService.MimeType.JSON);
}

/**
 * Rode esta funcao UMA vez no editor (botao Executar). Ela cria o segredo, guarda nas propriedades
 * do script e mostra no "Registro de execucao" para voce copiar para RM_GMAIL_SCRIPT_SEGREDO.
 * Na primeira execucao o Google pede permissao para enviar e-mail em seu nome: aceite.
 */
function criarSegredo() {
  var segredo = (Utilities.getUuid() + Utilities.getUuid()).replace(/-/g, '');
  PropertiesService.getScriptProperties().setProperty('SEGREDO', segredo);
  MailApp.getRemainingDailyQuota(); // forca o pedido de permissao de envio agora
  Logger.log('Copie para RM_GMAIL_SCRIPT_SEGREDO no Render: ' + segredo);
}
