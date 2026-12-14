package models;

public enum StatusObjeto {
    ACHADO("Achado"),
    PERDIDO("Perdido"),
    DEVOLVIDO("Devolvido");

    private final String rotulo;

    StatusObjeto(String rotulo) {
        this.rotulo = rotulo;
    }

    // Texto bonito para mostrar nas telas (ex: ${objeto.statusObjeto.rotulo})
    public String getRotulo() {
        return rotulo;
    }
}