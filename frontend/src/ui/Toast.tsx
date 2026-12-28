import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react';

type Avisar = (texto: string) => void;
const Contexto = createContext<Avisar>(() => {});

/** Aviso curto que some sozinho, para confirmar que algo foi salvo sem tirar a pessoa da tela. */
export function ProvedorAvisos({ children }: { children: ReactNode }) {
  const [texto, setTexto] = useState<string | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const avisar = useCallback<Avisar>((t) => {
    setTexto(t);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => setTexto(null), 3200);
  }, []);
  useEffect(() => () => clearTimeout(timer.current), []);
  return (
    <Contexto.Provider value={avisar}>
      {children}
      <div aria-live="polite" role="status">
        {texto && <div className="aviso-toast">{texto}</div>}
      </div>
    </Contexto.Provider>
  );
}

export const useAvisar = () => useContext(Contexto);
