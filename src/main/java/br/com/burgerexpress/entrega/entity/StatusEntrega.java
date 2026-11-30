package br.com.burgerexpress.entrega.entity;


public enum StatusEntrega {

    AGUARDANDO_COLETA {
        @Override
        public boolean podeTransicionarPara(StatusEntrega destino) {
            return destino == EM_ROTA;
        }
    },
    EM_ROTA {
        @Override
        public boolean podeTransicionarPara(StatusEntrega destino) {
            return destino == ENTREGUE;
        }
    },
    ENTREGUE {
        @Override
        public boolean podeTransicionarPara(StatusEntrega destino) {
            return false;
        }
    };

    public abstract boolean podeTransicionarPara(StatusEntrega destino);
}
