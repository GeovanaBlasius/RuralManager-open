package br.com.ruralmanager.suporte;

/** Disparado quando um chamado novo e salvo; tratado so depois do commit. */
public record ChamadoCriado(Long chamadoId, boolean sensivel) {
}
