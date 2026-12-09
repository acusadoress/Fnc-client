package com.fnc.client.setting;

/** Uma opcao configuravel de um mod (aparece na tela OPCOES). */
public abstract class Setting {
    public final String id;
    public final String name;

    protected Setting(String id, String name) {
        this.id = id;
        this.name = name;
    }

    /** Valor salvo na config como texto. */
    public abstract String save();

    /** Carrega do texto salvo (ignora valores invalidos). */
    public abstract void load(String value);

    public abstract void reset();
}
