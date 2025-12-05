package pt.ubi.pdm.security.model;

import com.google.gson.annotations.SerializedName;

public class Ocorrencia {
    @SerializedName("id")
    private String id;

    @SerializedName("latitude")
    private Double latitude;

    @SerializedName("longitude")
    private Double longitude;

    @SerializedName("local")
    private String local;

    @SerializedName("tipo")
    private String tipo;

    @SerializedName("descricao")
    private String descricao;

    @SerializedName("data")
    private String data;

    @SerializedName("estado")
    private String estado;
    
    // Campos adicionais da API ArcGIS
    @SerializedName("OBJECTID")
    private String objectId;
    
    @SerializedName("Natureza")
    private String natureza;
    
    @SerializedName("Distrito")
    private String distrito;
    
    @SerializedName("Concelho")
    private String concelho;
    
    @SerializedName("Freguesia")
    private String freguesia;
    
    @SerializedName("EstadoOcorrencia")
    private String estadoOcorrencia;
    
    @SerializedName("DataOcorrencia")
    private String dataOcorrencia;
    
    @SerializedName("HoraOcorrencia")
    private String horaOcorrencia;
    
    @SerializedName("MeiosTerrestres")
    private String meiosTerrestres;
    
    @SerializedName("MeiosAereos")
    private String meiosAereos;
    
    @SerializedName("OperacionaisTerrestres")
    private String operacionaisTerrestres;
    
    @SerializedName("OperacionaisAereos")
    private String operacionaisAereos;
    
    // Mapa para armazenar campos adicionais dinamicamente
    private java.util.Map<String, String> camposExtras;

    // Getters
    public String getId() {
        return id;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getLocal() {
        return local;
    }

    public String getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getData() {
        return data;
    }

    public String getEstado() {
        return estado;
    }

    // Setters
    public void setId(String id) {
        this.id = id;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public void setData(String data) {
        this.data = data;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
    
    // Getters para campos adicionais
    public String getObjectId() {
        return objectId;
    }
    
    public String getNatureza() {
        return natureza;
    }
    
    public String getDistrito() {
        return distrito;
    }
    
    public String getConcelho() {
        return concelho;
    }
    
    public String getFreguesia() {
        return freguesia;
    }
    
    public String getEstadoOcorrencia() {
        return estadoOcorrencia;
    }
    
    public String getDataOcorrencia() {
        return dataOcorrencia;
    }
    
    public String getHoraOcorrencia() {
        return horaOcorrencia;
    }
    
    public String getMeiosTerrestres() {
        return meiosTerrestres;
    }
    
    public String getMeiosAereos() {
        return meiosAereos;
    }
    
    public String getOperacionaisTerrestres() {
        return operacionaisTerrestres;
    }
    
    public String getOperacionaisAereos() {
        return operacionaisAereos;
    }
    
    public java.util.Map<String, String> getCamposExtras() {
        return camposExtras;
    }
    
    // Setters para campos adicionais
    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }
    
    public void setNatureza(String natureza) {
        this.natureza = natureza;
    }
    
    public void setDistrito(String distrito) {
        this.distrito = distrito;
    }
    
    public void setConcelho(String concelho) {
        this.concelho = concelho;
    }
    
    public void setFreguesia(String freguesia) {
        this.freguesia = freguesia;
    }
    
    public void setEstadoOcorrencia(String estadoOcorrencia) {
        this.estadoOcorrencia = estadoOcorrencia;
    }
    
    public void setDataOcorrencia(String dataOcorrencia) {
        this.dataOcorrencia = dataOcorrencia;
    }
    
    public void setHoraOcorrencia(String horaOcorrencia) {
        this.horaOcorrencia = horaOcorrencia;
    }
    
    public void setMeiosTerrestres(String meiosTerrestres) {
        this.meiosTerrestres = meiosTerrestres;
    }
    
    public void setMeiosAereos(String meiosAereos) {
        this.meiosAereos = meiosAereos;
    }
    
    public void setOperacionaisTerrestres(String operacionaisTerrestres) {
        this.operacionaisTerrestres = operacionaisTerrestres;
    }
    
    public void setOperacionaisAereos(String operacionaisAereos) {
        this.operacionaisAereos = operacionaisAereos;
    }
    
    public void setCamposExtras(java.util.Map<String, String> camposExtras) {
        this.camposExtras = camposExtras;
    }
}

