import { describe, expect, it } from 'vitest';
import { deveTentarDeNovo } from './client';

const base = { metodo: 'GET', falhouRede: false, semInternet: false };

describe('deveTentarDeNovo (servidor acordando)', () => {
  it('repete GET quando a conexão falha', () => {
    expect(deveTentarDeNovo({ ...base, falhouRede: true })).toBe(true);
  });

  it('não repete POST que falhou na rede (poderia duplicar o lançamento)', () => {
    expect(deveTentarDeNovo({ ...base, metodo: 'POST', falhouRede: true })).toBe(false);
  });

  it('repete qualquer método quando o proxy responde 502/503/504 em HTML', () => {
    expect(deveTentarDeNovo({ ...base, metodo: 'POST', status: 503, tipoConteudo: 'text/html' })).toBe(true);
    expect(deveTentarDeNovo({ ...base, status: 502, tipoConteudo: null })).toBe(true);
  });

  it('não repete 503 da própria API (JSON)', () => {
    expect(deveTentarDeNovo({ ...base, status: 503, tipoConteudo: 'application/problem+json' })).toBe(false);
  });

  it('não repete sem internet nem em erro comum', () => {
    expect(deveTentarDeNovo({ ...base, falhouRede: true, semInternet: true })).toBe(false);
    expect(deveTentarDeNovo({ ...base, status: 422, tipoConteudo: 'application/problem+json' })).toBe(false);
    expect(deveTentarDeNovo({ ...base, status: 500, tipoConteudo: 'text/html' })).toBe(false);
  });
});
