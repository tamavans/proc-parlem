package es.gossan.proc.parlem.energia;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.apache.commons.lang3.StringUtils;
import org.threeten.bp.OffsetDateTime;

import es.gossan.it.gossan.client.OffsetDateTimeUtils;
import es.gossan.it.gossan.client.api.AuthenticationRestControllerApi;
import es.gossan.it.gossan.client.api.ControllerCcAbonadoApi;
import es.gossan.it.gossan.client.api.ControllerCcAbonadoServicioApi;
import es.gossan.it.gossan.client.api.ControllerCcClienteApi;
import es.gossan.it.gossan.client.api.ControllerGeLocalidadApi;
import es.gossan.it.gossan.client.api.ControllerGeProvinciaApi;
import es.gossan.it.gossan.client.api.ControllerGsParamApi;
import es.gossan.it.gossan.client.api.ControllerMailApi;
import es.gossan.it.gossan.client.api.ControllerMkPaqueteServicioApi;
import es.gossan.it.gossan.client.api.ControllerMkPaquetesApi;
import es.gossan.it.gossan.client.api.ControllerMkServiciosApi;
import es.gossan.it.gossan.client.model.AbonadoServicioCCDTO;
import es.gossan.it.gossan.client.model.AbonadosCCDTO;
import es.gossan.it.gossan.client.model.AtributosDTO;
import es.gossan.it.gossan.client.model.AuthenticationRequest;
import es.gossan.it.gossan.client.model.AuthenticationResponse;
import es.gossan.it.gossan.client.model.CATClienteDTO;
import es.gossan.it.gossan.client.model.CatImpositivaBIDTO;
import es.gossan.it.gossan.client.model.CiclosBIDTO;
import es.gossan.it.gossan.client.model.ClienteAtributoCCDTO;
import es.gossan.it.gossan.client.model.ClienteCCDTO;
import es.gossan.it.gossan.client.model.DireccionCCDTO;
import es.gossan.it.gossan.client.model.DireccionClienteCCDTO;
import es.gossan.it.gossan.client.model.FormaPagoCODTO;
import es.gossan.it.gossan.client.model.GRPImpresionDTO;
import es.gossan.it.gossan.client.model.LocalidadGEDTO;
import es.gossan.it.gossan.client.model.MailDTO;
import es.gossan.it.gossan.client.model.NumSerieBIDTO;
import es.gossan.it.gossan.client.model.PaisGEDTO;
import es.gossan.it.gossan.client.model.PaqueteServicioMKDTO;
import es.gossan.it.gossan.client.model.PaquetesMKDTO;
import es.gossan.it.gossan.client.model.ParamGSDTO;
import es.gossan.it.gossan.client.model.ProvinciaGEDTO;
import es.gossan.it.gossan.client.model.ServiciosMKDTO;
import es.gossan.it.gossan.client.model.TipoCalleCCDTO;
import es.gossan.it.gossan.client.model.TipoDireccionCCDTO;
import es.gossan.it.gossan.client.model.TipoIdentificadorCCDTO;
import es.gossan.it.gossan.client.model.TipoImpresionGEDTO;
import es.gossan.it.rest.client.ApiException;

public class Cdrs {

    private static final String PATTERN_YYYYMMDDHHMMSS = "yyyyMMddHHmmss";
    private static final String TIME_000000 = "000000";

    private class RangoFecha {
        private OffsetDateTime fecDesde;
        private OffsetDateTime fecHasta;

        public OffsetDateTime getFecDesde() {
            return fecDesde;
        }

        public void setFecDesde(OffsetDateTime fecDesde) {
            this.fecDesde = fecDesde;
        }

        public OffsetDateTime getFecHasta() {
            return fecHasta;
        }

        public void setFecHasta(OffsetDateTime fecHasta) {
            this.fecHasta = fecHasta;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }

            RangoFecha rangoFecha = (RangoFecha) obj;
            return Objects.equals(fecDesde, rangoFecha.fecDesde) && Objects.equals(fecHasta, rangoFecha.fecHasta);
        }

        @Override
        public int hashCode() {
            return Objects.hash(fecDesde, fecHasta);
        }
    }

    private static final String TOKEN_COMA = ",";
    private static final String TOKEN_PTOCOMA = ";";

    private static final String MESSAGE_FALTA_PARAMETRO = "Falta parámetro %s";

    private static final long ID_TIPO_DIRECCION_INSTALACION = 4;
    private static final long ID_TIPO_DIRECCION_FACTURACION = 2;
    private static final long ID_TIPO_IDENTIFICADOR_SIN_VALIDAR = 7;
    private static final long ID_PAIS_ESPANIA = 340;

    private static final String OPERADOR = "ENERGIA";

    private static final String PARAM_SFTP_SERVER = OPERADOR + "_SFTP_SERVER";
    private static final String PARAM_SFTP_PORT = OPERADOR + "_SFTP_PORT";
    private static final String PARAM_SFTP_USER = OPERADOR + "_SFTP_USER";
    private static final String PARAM_SFTP_PASS = OPERADOR + "_SFTP_PASS";
    private static final String PARAM_SFTP_DIR = OPERADOR + "_SFTP_DIR";
    private static final String PARAM_LOCAL_DIR = OPERADOR + "_LOCAL_DIR";
    private static final String PARAM_COD_CAT_CLIENTE = OPERADOR + "_COD_CAT_CLIENTE";
    private static final String PARAM_COD_CAT_IMPOSITIVA = OPERADOR + "_COD_CAT_IMPOSITIVA";
    private static final String PARAM_COD_CICLO = OPERADOR + "_COD_CICLO";
    private static final String PARAM_COD_FORMAPAGO = OPERADOR + "_COD_FORMAPAGO";
    private static final String PARAM_COD_GRP_IMPRESION = OPERADOR + "_COD_GRP_IMPRESION";
    private static final String PARAM_COD_TIPO_IMPRESION = OPERADOR + "_COD_TIPO_IMPRESION";
    private static final String PARAM_COD_PAQUETE_ENERGIA = OPERADOR + "_COD_PAQUETE_ENERGIA";
    private static final String PARAM_COD_SERVICIO_ENERGIA = OPERADOR + "_COD_SERVICIO_ENERGIA";
    private static final String PARAM_COD_PAQUETES_2P_3P = OPERADOR + "_COD_PAQUETES_2P_3P";
    private static final String PARAM_MAIL_NOTIFICACIONES = OPERADOR + "_MAIL_NOTIFICACIONES";
    private static final String PARAM_COD_TIPO_CALLE = OPERADOR + "_COD_TIPO_CALLE";
    private static final String PARAM_COD_NUM_SERIE = OPERADOR + "_COD_NUM_SERIE";
    private static final String PARAM_COD_ATRIBUTO_TIPO_CLIENTE_ENERGIA = OPERADOR + "_COD_ATRIBUTO_TIPO_CLIENTE_ENERGIA";
    private static final String PARAM_VALOR_ATRIBUTO_TIPO_CLIENTE_ENERGIA = OPERADOR + "_VALOR_ATRIBUTO_TIPO_CLIENTE_ENERGIA";

    private static final char CSV_SEPARATOR = ';';
    private static final char CSV_QUOTE_CHARACTER = '"';
    private static final int CSV_SKIP_LINES = 1;

    private static final int KEY_CDR_FISCALIDNUMBER = 0;
    private static final int KEY_CDR_FIRSTNAME = 1;
    private static final int KEY_CDR_LASTNAME = 2;
    private static final int KEY_CDR_PHONE1 = 3;
    private static final int KEY_CDR_PHONE2 = 4;
    private static final int KEY_CDR_EMAIL = 5;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_GENDER = 6;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_BIRTHDATE = 7;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_BILLINGEMAIL = 8;
    private static final int KEY_CDR_BILLINGSTATE = 9;
    private static final int KEY_CDR_BILLINGSTREET = 10;
    private static final int KEY_CDR_BILLINGPOSTALCODE = 11;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_BILLINGCOUNTRY = 12;
    private static final int KEY_CDR_BILLINGCITY = 13;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_SHIPPINGSTATE = 14;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_SHIPPINGSTREET = 15;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_SHIPPINGPOSTALCODE = 16;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_SHIPPINGCOUNTRY = 17;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_SHIPPINGCITY = 18;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_CLIENTTYPE = 19;
    @SuppressWarnings("unused")
    private static final int KEY_CDR_STATUS = 20;
    private static final int KEY_CDR_FECHAALTAENERGIA = 21;
    private static final int KEY_CDR_FECHABAJAENERGIA = 22;

    private String beGossanUsername;
    private String beGossanPasswrod;

    private String nombreCdrToLoad;

    private String sftpServer;
    private int sftpPort;
    private String sftpUser;
    private String sftpPass;
    private String sftpDir;
    private String localDir;

    private long codCatCliente;
    private long codCatImpositiva;
    private long codCiclo;
    private long codFormapago;
    private long codGrpImpresion;
    private long codTipoImpresion;
    private long codPaqueteEnergia;
    private long codServicioEnergia;
    private List<Long> idPaquetes2P3P = new ArrayList<>();
    private String mailNotificaciones;
    private long codTipoCalle;
    private long codNumSerie;
    private long codAtributoTipoClienteEnergia;
    private String valorAtributoTipoClienteEnergia;

    private PaquetesMKDTO paqueteEnergia;
    private ServiciosMKDTO servicioEnergia;

    private AuthenticationRestControllerApi authenticationRestControllerApi;
    private ControllerGsParamApi controllerGsParamApi;
    private ControllerCcClienteApi controllerCcClienteApi;
    private ControllerGeProvinciaApi controllerGeProvinciaApi;
    private ControllerGeLocalidadApi controllerGeLocalidadApi;
    private ControllerCcAbonadoApi controllerCcAbonadoApi;
    private ControllerCcAbonadoServicioApi controllerCcAbonadoServicioApi;
    private ControllerMkPaqueteServicioApi controllerMkPaqueteServicioApi;
    private ControllerMkPaquetesApi controllerMkPaquetesApi;
    private ControllerMkServiciosApi controllerMkServiciosApi;
    private ControllerMailApi controllerMailApi;

    private List<String> listIncidencias = new ArrayList<>();

    public Cdrs(String beGossanBasePath, String beGossanUsername, String beGossanPassword) {
        this.beGossanUsername = beGossanUsername;
        this.beGossanPasswrod = beGossanPassword;

        authenticationRestControllerApi = new AuthenticationRestControllerApi();
        authenticationRestControllerApi.getApiClient().setBasePath(beGossanBasePath);

        controllerGsParamApi = new ControllerGsParamApi();
        controllerGsParamApi.getApiClient().setBasePath(beGossanBasePath);

        controllerCcClienteApi = new ControllerCcClienteApi();
        controllerCcClienteApi.getApiClient().setBasePath(beGossanBasePath);

        controllerGeProvinciaApi = new ControllerGeProvinciaApi();
        controllerGeProvinciaApi.getApiClient().setBasePath(beGossanBasePath);

        controllerGeLocalidadApi = new ControllerGeLocalidadApi();
        controllerGeLocalidadApi.getApiClient().setBasePath(beGossanBasePath);

        controllerCcAbonadoApi = new ControllerCcAbonadoApi();
        controllerCcAbonadoApi.getApiClient().setBasePath(beGossanBasePath);

        controllerCcAbonadoServicioApi = new ControllerCcAbonadoServicioApi();
        controllerCcAbonadoServicioApi.getApiClient().setBasePath(beGossanBasePath);

        controllerMkPaqueteServicioApi = new ControllerMkPaqueteServicioApi();
        controllerMkPaqueteServicioApi.getApiClient().setBasePath(beGossanBasePath);

        controllerMkPaquetesApi = new ControllerMkPaquetesApi();
        controllerMkPaquetesApi.getApiClient().setBasePath(beGossanBasePath);

        controllerMkServiciosApi = new ControllerMkServiciosApi();
        controllerMkServiciosApi.getApiClient().setBasePath(beGossanBasePath);

        controllerMailApi = new ControllerMailApi();
        controllerMailApi.getApiClient().setBasePath(beGossanBasePath);
    }

    public void importar(String nombreCdrToLoad) {
        try {
            this.nombreCdrToLoad = nombreCdrToLoad;

            AuthenticationRequest authenticationRequest = new AuthenticationRequest();
            authenticationRequest.setUsername(beGossanUsername);
            authenticationRequest.setPassword(beGossanPasswrod);

            AuthenticationResponse authenticationResponse = authenticationRestControllerApi.createAuthenticationTokenUsingPOST(authenticationRequest);

            controllerGsParamApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerCcClienteApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerGeProvinciaApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerGeLocalidadApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerCcAbonadoApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerCcAbonadoServicioApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerMkPaqueteServicioApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerMkPaquetesApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerMkServiciosApi.getApiClient().setApiKey(authenticationResponse.getToken());
            controllerMailApi.getApiClient().setApiKey(authenticationResponse.getToken());

            loadParametros();

            paqueteEnergia = controllerMkPaquetesApi.obtenerPorIDUsingGET(codPaqueteEnergia);
            servicioEnergia = controllerMkServiciosApi.obtenerPorIDUsingGET(codServicioEnergia);

            procesarCdrs();

            notificaciones(null);
        } catch (Exception e) {
            notificaciones(e);
        }
    }

    private String[] tokenizer(String value) {
        if (value != null && !StringUtils.isBlank(value)) {
            return StringUtils.split(StringUtils.replace(value, TOKEN_COMA, TOKEN_PTOCOMA), TOKEN_PTOCOMA);
        }

        return new String[] {};
    }

    private void notificaciones(Exception exception) {
        try {
            if (!listIncidencias.isEmpty()) {
                System.out.println("--- Incidencias ---");
                System.out.println(listIncidencias);
            }

            if (exception != null) {
                System.out.println();
                System.out.println("--- Error ---");
                exception.printStackTrace();
            }

            if (!StringUtils.isBlank(mailNotificaciones) && (!listIncidencias.isEmpty() || exception != null)) {

                Map<String, Object> values = new HashMap<>();

                if (exception != null) {
                    values.put("-", String.format("Error: %s %s", exception.getMessage(), Arrays.toString(exception.getStackTrace())));
                }

                if (!listIncidencias.isEmpty()) {
                    for (String incidenciaLoop : listIncidencias) {
                        values.put("-", incidenciaLoop);
                    }
                }

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);

                params.put("title", "Incidencias producidas en la importación de descuentos por energía");

                MailDTO mail = new MailDTO();
                mail.setSubject("Incidencias en clase " + this.getClass().getName());
                mail.setMails(Arrays.asList(tokenizer(mailNotificaciones)));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                controllerMailApi.enviarUsingPOST(mail);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadParametros() throws ApiException, GosException {
        List<ParamGSDTO> listParam = controllerGsParamApi.obtenerTodosUsingGET();

        for (ParamGSDTO paramLoop : listParam) {
            if (paramLoop.getKey().equals(PARAM_SFTP_SERVER)) {
                sftpServer = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_SFTP_PORT)) {
                sftpPort = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_SFTP_USER)) {
                sftpUser = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_SFTP_PASS)) {
                sftpPass = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_SFTP_DIR)) {
                sftpDir = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_LOCAL_DIR)) {
                localDir = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_COD_CAT_CLIENTE)) {
                codCatCliente = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_CAT_IMPOSITIVA)) {
                codCatImpositiva = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_CICLO)) {
                codCiclo = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_FORMAPAGO)) {
                codFormapago = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_GRP_IMPRESION)) {
                codGrpImpresion = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_TIPO_IMPRESION)) {
                codTipoImpresion = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_PAQUETE_ENERGIA)) {
                codPaqueteEnergia = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_SERVICIO_ENERGIA)) {
                codServicioEnergia = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_PAQUETES_2P_3P)) {
                String[] splitId = StringUtils.split(paramLoop.getValor(), ",");

                for (String idLoop : splitId) {
                    idPaquetes2P3P.add(Long.parseLong(idLoop));
                }
            } else if (paramLoop.getKey().equals(PARAM_MAIL_NOTIFICACIONES)) {
                mailNotificaciones = paramLoop.getValor();
            } else if (paramLoop.getKey().equals(PARAM_COD_TIPO_CALLE)) {
                codTipoCalle = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_NUM_SERIE)) {
                codNumSerie = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_COD_ATRIBUTO_TIPO_CLIENTE_ENERGIA)) {
                codAtributoTipoClienteEnergia = Integer.parseInt(paramLoop.getValor());
            } else if (paramLoop.getKey().equals(PARAM_VALOR_ATRIBUTO_TIPO_CLIENTE_ENERGIA)) {
                valorAtributoTipoClienteEnergia = paramLoop.getValor();
            }
        }

        if (StringUtils.isBlank(sftpServer))
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_SFTP_SERVER));

        if (sftpPort == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_SFTP_PORT));

        if (StringUtils.isBlank(sftpUser))
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_SFTP_USER));

        if (StringUtils.isBlank(sftpPass))
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_SFTP_PASS));

        if (StringUtils.isBlank(sftpDir))
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_SFTP_DIR));

        if (StringUtils.isBlank(localDir))
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_LOCAL_DIR));

        if (codCatCliente == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_CAT_CLIENTE));

        if (codCatImpositiva == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_CAT_IMPOSITIVA));

        if (codCiclo == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_CICLO));

        if (codFormapago == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_FORMAPAGO));

        if (codGrpImpresion == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_GRP_IMPRESION));

        if (codTipoImpresion == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_TIPO_IMPRESION));

        if (codPaqueteEnergia == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_PAQUETE_ENERGIA));

        if (codServicioEnergia == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_SERVICIO_ENERGIA));

        if (idPaquetes2P3P.isEmpty())
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_PAQUETES_2P_3P));

        if (mailNotificaciones.isEmpty())
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_MAIL_NOTIFICACIONES));

        if (codTipoCalle == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_TIPO_CALLE));

        if (codNumSerie == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_NUM_SERIE));

        if (codAtributoTipoClienteEnergia == 0)
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_COD_ATRIBUTO_TIPO_CLIENTE_ENERGIA));

        if (valorAtributoTipoClienteEnergia.isEmpty())
            throw new GosException(String.format(MESSAGE_FALTA_PARAMETRO, PARAM_VALOR_ATRIBUTO_TIPO_CLIENTE_ENERGIA));
    }

    private void procesarCdrs() throws GosException {
        DownloadManagerSFTP downloadManagerSFTP = new DownloadManagerSFTP(sftpServer, sftpPort, sftpUser, sftpPass, sftpDir,
                StringUtils.isNotBlank(nombreCdrToLoad) ? nombreCdrToLoad : "*.csv", localDir);

        downloadManagerSFTP.connect();

        // Descargo la lista de todos los cdrs
        List<RemoteFile> listRemoteFile = downloadManagerSFTP.ls();

        // Ordeno la lista en orden ascendete ya que el último registro de cada cliente es el que vamos a procesar
        Collections.sort(listRemoteFile, new Comparator<RemoteFile>() {

            @Override
            public int compare(RemoteFile o1, RemoteFile o2) {
                return o1.getFilename().compareTo(o2.getFilename());
            }
        });

        // Como solo es válido el último registro de cada cliente, cargamos todos los registros en un map para quedarnos con el útlimo registro.
        Map<String, List<String>> mapCdrRow = new TreeMap<>();

        for (RemoteFile remoteFileLoop : listRemoteFile) {
            CdrFile cdrFile = downloadManagerSFTP.download(remoteFileLoop);

            // Si no se ha descargado el cdr porque ya existe, devuelve un nulo
            if (cdrFile != null)
                cdrToMap(cdrFile, mapCdrRow);
        }

        downloadManagerSFTP.disconnect();

        // Proceso los registros
        mapCdrRow.forEach(new BiConsumer<String, List<String>>() {

            @Override
            public void accept(String t, List<String> cdrRow) {
                try {
                    procesarRegistro(cdrRow);
                } catch (GosException e) {
                    listIncidencias.add(String.format("Warning procesando registro %s: %s", cdrRow.toString(), e.getMessage()));
                } catch (ApiException e) {
                    listIncidencias.add(String.format("Error procesando registro %s: %s [%s]", cdrRow.toString(), e.getResponseBody(),
                            Arrays.toString(e.getStackTrace())));
                } catch (Exception e) {
                    listIncidencias.add(String.format("Error procesando registro %s: %s [%s]", cdrRow.toString(), e.getMessage(),
                            Arrays.toString(e.getStackTrace())));
                }
            }
        });
    }

    /**
     * Carga en el map las rows de cada cdr indexado por el NIF del cliente. Si el NIF existe será reemplazada la entrada
     */
    private void cdrToMap(CdrFile cdrFile, Map<String, List<String>> mapCdrRow) throws GosException {
        ReaderCSV readerCSV = new ReaderCSV(StandardCharsets.UTF_8, CSV_SEPARATOR, CSV_QUOTE_CHARACTER, CSV_SKIP_LINES);

        List<List<String>> cdrList = readerCSV.readCdr(cdrFile);

        cdrList.forEach(new Consumer<List<String>>() {

            @Override
            public void accept(List<String> cdrRow) {

                if (mapCdrRow.containsKey(cdrRow.get(KEY_CDR_FISCALIDNUMBER))) {
                    OffsetDateTime fecDesdeDescuento;
                    String date = limpiarCadenaNull(cdrRow.get(KEY_CDR_FECHAALTAENERGIA));

                    if (StringUtils.isBlank(date)) {
                        fecDesdeDescuento = null;
                    } else {
                        fecDesdeDescuento = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
                    }

                    OffsetDateTime fecHastaDescuento;
                    date = limpiarCadenaNull(cdrRow.get(KEY_CDR_FECHABAJAENERGIA));

                    if (StringUtils.isBlank(date)) {
                        fecHastaDescuento = null;
                    } else {
                        fecHastaDescuento = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
                    }

                    List<String> cdrRowMap = mapCdrRow.get(cdrRow.get(KEY_CDR_FISCALIDNUMBER));

                    OffsetDateTime fecDesdeDescuentoMap;
                    date = limpiarCadenaNull(cdrRowMap.get(KEY_CDR_FECHAALTAENERGIA));

                    if (StringUtils.isBlank(date)) {
                        fecDesdeDescuentoMap = null;
                    } else {
                        fecDesdeDescuentoMap = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
                    }

                    OffsetDateTime fecHastaDescuentoMap;
                    date = limpiarCadenaNull(cdrRowMap.get(KEY_CDR_FECHABAJAENERGIA));

                    if (StringUtils.isBlank(date)) {
                        fecHastaDescuentoMap = null;
                    } else {
                        fecHastaDescuentoMap = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
                    }

                    // Nos quedamos con la fecha desde menor
                    if (fecDesdeDescuento != null && fecDesdeDescuentoMap != null) {
                        if (fecDesdeDescuento.compareTo(fecDesdeDescuentoMap) < 0) {
                            cdrRowMap.set(KEY_CDR_FECHAALTAENERGIA, cdrRow.get(KEY_CDR_FECHAALTAENERGIA));
                        }
                    } else if (fecDesdeDescuento != null) {
                        cdrRowMap.set(KEY_CDR_FECHAALTAENERGIA, cdrRow.get(KEY_CDR_FECHAALTAENERGIA));
                    }

                    // Nos quedamos con la fecha desde mayor o nula
                    if (fecHastaDescuento != null && fecHastaDescuentoMap != null) {
                        if (fecHastaDescuento.compareTo(fecHastaDescuentoMap) > 0) {
                            cdrRowMap.set(KEY_CDR_FECHABAJAENERGIA, cdrRow.get(KEY_CDR_FECHABAJAENERGIA));
                        }
                    } else if (fecHastaDescuento == null && fecHastaDescuentoMap != null) {
                        cdrRowMap.set(KEY_CDR_FECHABAJAENERGIA, cdrRow.get(KEY_CDR_FECHABAJAENERGIA));
                    }
                } else {
                    mapCdrRow.put(limpiarCadenaNull(cdrRow.get(KEY_CDR_FISCALIDNUMBER)), cdrRow);
                }
            }
        });
    }

    private void procesarRegistro(List<String> cdrRow) throws ApiException, GosException {
        ClienteCCDTO cliente = getCliente(cdrRow);

        OffsetDateTime fecDesdeDescuento;
        String date = limpiarCadenaNull(cdrRow.get(KEY_CDR_FECHAALTAENERGIA));

        if (StringUtils.isBlank(date)) {
            fecDesdeDescuento = null;
        } else {
            fecDesdeDescuento = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
        }

        OffsetDateTime fecHastaDescuento;
        date = limpiarCadenaNull(cdrRow.get(KEY_CDR_FECHABAJAENERGIA));

        if (StringUtils.isBlank(date)) {
            fecHastaDescuento = null;
        } else {
            fecHastaDescuento = OffsetDateTimeUtils.parse(date + TIME_000000, PATTERN_YYYYMMDDHHMMSS);
        }

        aplicarDescuentoEnergia(cliente, fecDesdeDescuento, fecHastaDescuento);
    }

    private void aplicarDescuentoEnergia(ClienteCCDTO cliente, OffsetDateTime fecDesdeDescuento, OffsetDateTime fecHastaDescuento)
            throws ApiException, GosException {
        AbonadosCCDTO abonadoSearch = new AbonadosCCDTO();

        ClienteCCDTO clienteSearch = new ClienteCCDTO();
        clienteSearch.setId(cliente.getId());

        abonadoSearch.setCliente(clienteSearch);

        List<AbonadosCCDTO> listAbonados = controllerCcAbonadoApi.searchUsingPOST(abonadoSearch);

        List<RangoFecha> listRandoAplicarDescuento = rangosAplicarDescuento(listAbonados, fecDesdeDescuento, fecHastaDescuento);

        AbonadosCCDTO abonadoEnergia = searchAbonadoPaqueteEnergia(listAbonados);

        PaqueteServicioMKDTO paqueteServicioEnegia = searchPaqueteServicioEnergia();

        if (abonadoEnergia == null && !listRandoAplicarDescuento.isEmpty()) {
            // Creamos abonado

            abonadoEnergia = new AbonadosCCDTO();
            abonadoEnergia.setCliente(cliente);
            abonadoEnergia.setTxtTerminal(paqueteEnergia.getName() + " " + cliente.getId());
            abonadoEnergia.setPaquete(paqueteEnergia);
            abonadoEnergia.setServicios(new ArrayList<>());
            abonadoEnergia.setCiclo(cliente.getCiclo());

            for (RangoFecha rangoFechaLoop : listRandoAplicarDescuento) {
                AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();

                abonadoServicio.setServicio(paqueteServicioEnegia.getServicio());
                abonadoServicio.setImpPrecio(paqueteServicioEnegia.getImpPrecio());
                abonadoServicio.setFecDesde(rangoFechaLoop.getFecDesde());
                abonadoServicio.setFecHasta(rangoFechaLoop.getFecHasta());

                abonadoEnergia.getServicios().add(abonadoServicio);

                if (abonadoEnergia.getFecInstalacion() == null || rangoFechaLoop.getFecDesde().compareTo(abonadoEnergia.getFecInstalacion()) < 0) {
                    abonadoEnergia.setFecInstalacion(rangoFechaLoop.getFecDesde());
                }
            }

            controllerCcAbonadoApi.createUsingPOST(abonadoEnergia);
        } else if (abonadoEnergia == null && listRandoAplicarDescuento.isEmpty()) {
            // No hacemos nada
        } else if (abonadoEnergia != null && !listRandoAplicarDescuento.isEmpty()) {
            // Actualizo
            abonadoEnergia.setServicios(new ArrayList<>());

            List<AbonadoServicioCCDTO> listAbonadoServicioBD = controllerCcAbonadoServicioApi.obtenerTodosPorAbonadoUsingGET(abonadoEnergia.getId());

            boolean updateAbonadoEnergia = false;

            // Recorremos todos los rangos verificando si ya existe los servicios de descuento en ese rango
            for (RangoFecha rangoFechaLoop : listRandoAplicarDescuento) {

                Iterator<AbonadoServicioCCDTO> iteratorAbonadoServicio = listAbonadoServicioBD.iterator();

                boolean haySolapeRango = false;

                // Recorro los servicios actuales del abonado
                while (iteratorAbonadoServicio.hasNext()) {

                    AbonadoServicioCCDTO abonadoServicioLoop = iteratorAbonadoServicio.next();

                    // Si es de energía y hay solape
                    if (abonadoServicioLoop.getServicio().getId().equals(servicioEnergia.getId()) //
                            && OffsetDateTimeUtils.overlapIntervalo(rangoFechaLoop.getFecDesde(), rangoFechaLoop.getFecHasta(),
                                    abonadoServicioLoop.getFecDesde(), abonadoServicioLoop.getFecHasta())) {

                        haySolapeRango = true;

                        if (OffsetDateTimeUtils.equalIntervalo(rangoFechaLoop.getFecDesde(), rangoFechaLoop.getFecHasta(),
                                abonadoServicioLoop.getFecDesde(), abonadoServicioLoop.getFecHasta())) {

                            abonadoEnergia.getServicios().add(abonadoServicioLoop);
                        } else {
                            abonadoServicioLoop.setFecDesde(rangoFechaLoop.getFecDesde());
                            abonadoServicioLoop.setFecHasta(rangoFechaLoop.getFecHasta());

                            abonadoEnergia.getServicios().add(abonadoServicioLoop);

                            updateAbonadoEnergia = true;
                        }

                        iteratorAbonadoServicio.remove();
                    }
                }

                // Llegado a este punto, si aún existe servicios de energía, se tienen que eliminar
                iteratorAbonadoServicio = listAbonadoServicioBD.iterator();

                abonadoEnergia.setServiciosBorrados(new ArrayList<>());

                while (iteratorAbonadoServicio.hasNext()) {
                    AbonadoServicioCCDTO abonadoServicioLoop = iteratorAbonadoServicio.next();

                    // Si es de energía
                    if (abonadoServicioLoop.getServicio().getId().equals(servicioEnergia.getId())) {
                        abonadoEnergia.getServiciosBorrados().add(abonadoServicioLoop);

                        updateAbonadoEnergia = true;

                        iteratorAbonadoServicio.remove();
                    }
                }

                // Si el rango no se solapa con ningún servicio opcional del abonado hay que añadirlo.
                if (!haySolapeRango) {
                    AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();

                    abonadoServicio.setServicio(paqueteServicioEnegia.getServicio());
                    abonadoServicio.setImpPrecio(paqueteServicioEnegia.getImpPrecio());
                    abonadoServicio.setFecDesde(rangoFechaLoop.getFecDesde());
                    abonadoServicio.setFecHasta(rangoFechaLoop.getFecHasta());

                    abonadoEnergia.getServicios().add(abonadoServicio);

                    updateAbonadoEnergia = true;
                }
            }

            if (updateAbonadoEnergia) {
                // Llegado a este punto si quedan servicio recuperados en la BD o son servicio que no son de energía o corresponde o servicios de
                // energía en rangos que no vienen en el fichero
                if (!listAbonadoServicioBD.isEmpty()) {
                    abonadoEnergia.getServicios().addAll(listAbonadoServicioBD);
                }

                controllerCcAbonadoApi.updateUsingPUT(abonadoEnergia);
            }
        } else if (abonadoEnergia != null && listRandoAplicarDescuento.isEmpty()) {
            // Elimino los servicios opcionales de energía
            abonadoEnergia = controllerCcAbonadoApi.obtenerPorIDUsingGET(abonadoEnergia.getId());

            List<AbonadoServicioCCDTO> abonadoServicioAbonadoEnergia = controllerCcAbonadoServicioApi
                    .obtenerTodosPorAbonadoUsingGET(abonadoEnergia.getId());

            if (abonadoServicioAbonadoEnergia != null && !abonadoServicioAbonadoEnergia.isEmpty()) {

                abonadoEnergia.setServiciosBorrados(new ArrayList<>());

                for (AbonadoServicioCCDTO abonadoServicioAbonadoEnergiaLoop : abonadoServicioAbonadoEnergia) {
                    if (abonadoServicioAbonadoEnergiaLoop.getServicio().getId().equals(servicioEnergia.getId())) {
                        abonadoEnergia.getServiciosBorrados().add(abonadoServicioAbonadoEnergiaLoop);
                    }
                }

                if (!abonadoEnergia.getServiciosBorrados().isEmpty()) {
                    controllerCcAbonadoApi.updateUsingPUT(abonadoEnergia);
                }
            }
        }
    }

    private PaqueteServicioMKDTO searchPaqueteServicioEnergia() throws ApiException, GosException {
        PaqueteServicioMKDTO paqueteServicio = new PaqueteServicioMKDTO();
        paqueteServicio.setPaquete(paqueteEnergia);
        paqueteServicio.setServicio(servicioEnergia);
        paqueteServicio.setFiltrarBaja(true);

        List<PaqueteServicioMKDTO> listPaqueteServicioPaqueteEnergia = controllerMkPaqueteServicioApi.searchUsingPOST(paqueteServicio);

        if (listPaqueteServicioPaqueteEnergia == null) {
            throw new GosException(String.format("No existe una configuración del servicio %s (%d) en el paquete %s (%d)", servicioEnergia.getName(),
                    servicioEnergia.getId(), paqueteEnergia.getName(), paqueteEnergia.getId()));
        } else {
            if (listPaqueteServicioPaqueteEnergia.size() > 1) {
                throw new GosException(String.format("Existe más de una entrada activa para el paquete %s (%d) y servicio %s (%d)",
                        servicioEnergia.getName(), servicioEnergia.getId(), paqueteEnergia.getName(), paqueteEnergia.getId()));
            } else {
                return listPaqueteServicioPaqueteEnergia.get(0);
            }
        }
    }

    /**
     * Busca el abonado que tiene asociado el paquete de energía.
     * 
     * @return El abonado que tiene asociado el paquete de energía, en otro caso null.
     */
    private AbonadosCCDTO searchAbonadoPaqueteEnergia(List<AbonadosCCDTO> listAbonados) {
        for (AbonadosCCDTO abonadoLoop : listAbonados) {
            if (abonadoLoop.getPaquete().getId().equals(codPaqueteEnergia)) {
                return abonadoLoop;
            }
        }

        return null;
    }

    /**
     * Cálcula los periodos en el que se puede aplicar el descuento atendiendo a las alta y bajas de abonados 2P y 3P y el rango de fechas del
     * descuento
     * 
     * @return Intervalos de fecha en el que se puede aplicar el descuento. Si no es posible aplicar el descuento el resultado será una lista vacía.
     */
    private List<RangoFecha> rangosAplicarDescuento(List<AbonadosCCDTO> listAbonados, OffsetDateTime fecDesdeDescuento,
            OffsetDateTime fecHastaDescuento) {
        List<RangoFecha> listRangoFecha = new ArrayList<>();

        // Si fecDesdeDescuento es nula, no es posible obtener los rangos a aplicar el descuento
        if (fecDesdeDescuento == null)
            return listRangoFecha;

        OffsetDateTime anio4000 = OffsetDateTimeUtils.of(4000, 1, 1, 0, 0, 0);

        if (fecHastaDescuento == null)
            fecHastaDescuento = anio4000;

        // Para cada abonado que tenga un paquete 2P y 3P verifico si hay solape ccon el rango de fechas de descuentos
        for (AbonadosCCDTO abonadoLoop : listAbonados) {

            if (abonadoLoop.getFecBaja() == null)
                abonadoLoop.setFecBaja(anio4000);

            if (abonadoLoop.getFecInstalacion() != null //
                    && idPaquetes2P3P.contains(abonadoLoop.getPaquete().getId()) //
                    && OffsetDateTimeUtils.overlapIntervalo(abonadoLoop.getFecInstalacion(), abonadoLoop.getFecBaja(), fecDesdeDescuento,
                            fecHastaDescuento)) {

                RangoFecha rangoFecha = new RangoFecha();

                if (abonadoLoop.getFecInstalacion().compareTo(fecDesdeDescuento) > 0) {
                    rangoFecha.setFecDesde(abonadoLoop.getFecInstalacion());
                } else {
                    rangoFecha.setFecDesde(fecDesdeDescuento);
                }

                if (abonadoLoop.getFecBaja().compareTo(fecHastaDescuento) < 0) {
                    rangoFecha.setFecHasta(abonadoLoop.getFecBaja());
                } else {
                    rangoFecha.setFecHasta(fecHastaDescuento);
                }

                if (!listRangoFecha.contains(rangoFecha)) {
                    listRangoFecha.add(rangoFecha);
                }
            }
        }

        // Verifico si hay solape entre los diferentes rangos de fecha
        boolean solapeGlobal = false;

        do {
            solapeGlobal = false;

            if (listRangoFecha.size() > 1) {

                List<RangoFecha> listRangoFechaTemp = new ArrayList<>();

                for (int i = 0; i <= listRangoFecha.size() - 2; i++) {

                    boolean solape = false;

                    for (int j = i + 1; j <= listRangoFecha.size() - 1; j++) {

                        if (OffsetDateTimeUtils.overlapIntervalo(listRangoFecha.get(i).fecDesde, //
                                listRangoFecha.get(i).fecHasta, //
                                listRangoFecha.get(j).fecDesde, //
                                listRangoFecha.get(j).fecHasta)) {

                            solapeGlobal = true;
                            solape = true;

                            RangoFecha rangoFecha = new RangoFecha();

                            if (listRangoFecha.get(i).getFecDesde().compareTo(listRangoFecha.get(j).getFecDesde()) < 0) {
                                rangoFecha.setFecDesde(listRangoFecha.get(i).getFecDesde());
                            } else {
                                rangoFecha.setFecDesde(listRangoFecha.get(j).getFecDesde());
                            }

                            if (listRangoFecha.get(i).getFecHasta().compareTo(listRangoFecha.get(j).getFecHasta()) > 0) {
                                rangoFecha.setFecHasta(listRangoFecha.get(i).getFecHasta());
                            } else {
                                rangoFecha.setFecHasta(listRangoFecha.get(j).getFecHasta());
                            }

                            if (!listRangoFechaTemp.contains(rangoFecha)) {
                                listRangoFechaTemp.add(rangoFecha);
                            }
                        }
                    }

                    if (!solape && !listRangoFechaTemp.contains(listRangoFecha.get(i))) {
                        listRangoFechaTemp.add(listRangoFecha.get(i));
                    }
                }

                listRangoFecha = listRangoFechaTemp;
            }
        } while (solapeGlobal);

        // Establecemos las fechas anio4000 a null
        for (RangoFecha rangoFechaLoop : listRangoFecha) {
            if (rangoFechaLoop.getFecHasta().equals(anio4000)) {
                rangoFechaLoop.setFecHasta(null);
            }
        }

        return listRangoFecha;
    }

    /**
     * Busca el cliente por NIF en el sistema, si no existe la crea.
     * 
     * @return Un cliente.
     */
    private ClienteCCDTO getCliente(List<String> cdrRow) throws ApiException, GosException {
        ClienteCCDTO cliente = new ClienteCCDTO();

        cliente.setTxtIndfiscal(limpiarCadenaNull(cdrRow.get(KEY_CDR_FISCALIDNUMBER)));

        // Busco el cliente, si no lo encuentro lo creo
        List<ClienteCCDTO> listCliente = controllerCcClienteApi.searchBasicUsingPOST(cliente);

        if (listCliente.isEmpty()) {
            // Propiedades obligatorias

            CATClienteDTO catCliente = new CATClienteDTO();
            catCliente.setId(codCatCliente);

            cliente.setCatCliente(catCliente);

            CatImpositivaBIDTO catImpositiva = new CatImpositivaBIDTO();
            catImpositiva.setId(codCatImpositiva);

            cliente.setCatImpositiva(catImpositiva);

            CiclosBIDTO ciclo = new CiclosBIDTO();
            ciclo.setId(codCiclo);

            cliente.setCiclo(ciclo);

            cliente.setDirecciones(createDireccionesCliente(limpiarCadenaNull(cdrRow.get(KEY_CDR_BILLINGSTREET)),
                    limpiarCadenaNull(cdrRow.get(KEY_CDR_BILLINGPOSTALCODE)), limpiarCadenaNull(cdrRow.get(KEY_CDR_BILLINGCITY)),
                    limpiarCadenaNull(cdrRow.get(KEY_CDR_BILLINGSTATE))));

            FormaPagoCODTO formaPago = new FormaPagoCODTO();
            formaPago.setId(codFormapago);

            cliente.setFormapago(formaPago);

            NumSerieBIDTO numSerie = new NumSerieBIDTO();
            numSerie.setId(codNumSerie);

            cliente.setNumSerie(numSerie);

            GRPImpresionDTO grpImpresion = new GRPImpresionDTO();
            grpImpresion.setId(codGrpImpresion);

            cliente.setGrpImpresion(grpImpresion);

            PaisGEDTO pais = new PaisGEDTO();
            pais.setId(ID_PAIS_ESPANIA);

            cliente.setNacionalidad(pais);

            TipoIdentificadorCCDTO tipoIdentificador = new TipoIdentificadorCCDTO();
            tipoIdentificador.setId(ID_TIPO_IDENTIFICADOR_SIN_VALIDAR);

            cliente.setTipoIdentificador(tipoIdentificador);

            TipoImpresionGEDTO tipoImpresion = new TipoImpresionGEDTO();
            tipoImpresion.setId(codTipoImpresion);

            cliente.setTipoImpresion(tipoImpresion);
            cliente.setTxtApellido(limpiarCadenaNull(cdrRow.get(KEY_CDR_LASTNAME)));
            cliente.setTxtNombre(limpiarCadenaNull(cdrRow.get(KEY_CDR_FIRSTNAME)));

            // Propiedades opcionales

            cliente.setTxtNumtelf1(limpiarCadenaNull(cdrRow.get(KEY_CDR_PHONE1)));
            cliente.setTxtNumtelf2(limpiarCadenaNull(cdrRow.get(KEY_CDR_PHONE2)));
            cliente.setTxtEmail(limpiarCadenaNull(cdrRow.get(KEY_CDR_EMAIL)));

            // Añado el atributo energía
            cliente.setAtributos(new ArrayList<>());
            ClienteAtributoCCDTO clienteAtributo = new ClienteAtributoCCDTO();
            AtributosDTO atributo = new AtributosDTO();
            atributo.setId(codAtributoTipoClienteEnergia);
            clienteAtributo.setAtributo(atributo);
            clienteAtributo.setValue(valorAtributoTipoClienteEnergia);
            cliente.getAtributos().add(clienteAtributo);

            return controllerCcClienteApi.createUsingPOST(cliente);
        } else {
            if (listCliente.size() > 1) {
                throw new GosException(String.format("Existe más de un cliente con el NIF/CIF %S", cliente.getTxtIndfiscal()));
            } else {
                return listCliente.get(0);
            }
        }
    }

    private List<DireccionClienteCCDTO> createDireccionesCliente(String calle, String codigoPostal, String nombreLocalidad, String nombreProvincia)
            throws ApiException {
        List<DireccionClienteCCDTO> listDireccionCliente = new ArrayList<>();

        ProvinciaGEDTO provincia = getProvicia(nombreProvincia);
        LocalidadGEDTO localidad = getLocalidad(nombreLocalidad, codigoPostal, provincia);

        TipoCalleCCDTO tipoCalle = new TipoCalleCCDTO();
        tipoCalle.setId(codTipoCalle);

        // Dirección instalación

        DireccionCCDTO direccion = new DireccionCCDTO();

        TipoDireccionCCDTO tipoDireccion = new TipoDireccionCCDTO();
        tipoDireccion.setId(ID_TIPO_DIRECCION_INSTALACION);

        direccion.setTipoDireccion(tipoDireccion);
        direccion.setTipoCalle(tipoCalle);
        direccion.setTxtCalle(calle);
        direccion.setCodPostal(codigoPostal);
        direccion.setLocalidad(localidad);

        DireccionClienteCCDTO direccionCliente = new DireccionClienteCCDTO();
        direccionCliente.setDireccion(direccion);

        listDireccionCliente.add(direccionCliente);

        // Dirección facturación

        direccion = new DireccionCCDTO();

        tipoDireccion = new TipoDireccionCCDTO();
        tipoDireccion.setId(ID_TIPO_DIRECCION_FACTURACION);

        direccion.setTipoDireccion(tipoDireccion);
        direccion.setTipoCalle(tipoCalle);
        direccion.setTxtCalle(calle);
        direccion.setCodPostal(codigoPostal);
        direccion.setLocalidad(localidad);

        direccionCliente = new DireccionClienteCCDTO();
        direccionCliente.setDireccion(direccion);

        listDireccionCliente.add(direccionCliente);

        return listDireccionCliente;
    }

    /**
     * Busca la provincia indicada en el parámetro en el sistema, si no existe la crea.
     * 
     * @return Una provincia con el nombre indicado en el parámetro.
     */
    private ProvinciaGEDTO getProvicia(String nombreProvincia) throws ApiException {
        ProvinciaGEDTO provincia = new ProvinciaGEDTO();
        provincia.setName(nombreProvincia);

        PaisGEDTO pais = new PaisGEDTO();
        pais.setId(ID_PAIS_ESPANIA);

        provincia.setPaisGEDTO(pais);

        // Busco la provincia, si no existe la creo
        List<ProvinciaGEDTO> listProvincia = controllerGeProvinciaApi.searchUsingPOST(provincia);

        if (listProvincia.isEmpty()) {
            return controllerGeProvinciaApi.createUsingPOST(provincia);
        } else {
            return listProvincia.get(0);
        }
    }

    /**
     * Busca la localidad indicada en el parámetro en el sistema, si no existe la crea.
     * 
     * @return Una localidad con el nombre indicado en el parámetro.
     * @throws ApiException
     */
    private LocalidadGEDTO getLocalidad(String nombreLocalidad, String codigoPostal, ProvinciaGEDTO provincia) throws ApiException {
        LocalidadGEDTO localidad = new LocalidadGEDTO();
        localidad.setName(nombreLocalidad);
        localidad.setProvinciaGEDTO(provincia);
        localidad.setPaisGEDTO(provincia.getPaisGEDTO());

        // Busco la localidad, si no existe la creo
        List<LocalidadGEDTO> listLocalidad = controllerGeLocalidadApi.searchUsingPOST(localidad);

        if (listLocalidad.isEmpty()) {
            localidad.setPostalCode(codigoPostal);

            return controllerGeLocalidadApi.createUsingPOST(localidad);
        } else {
            return listLocalidad.get(0);
        }
    }

    /**
     * Elimina la cadena null, no tiene en cuenta mayúsculas ni minúsculas, y elimina espacios en blanco al principio y fin.
     * 
     * @return La cadena sin la cadena null ni espacios en blanco al principio y fin.
     */
    private String limpiarCadenaNull(String str) {
        return StringUtils.trimToNull(StringUtils.replaceIgnoreCase(str, "null", ""));
    }

    public static void main(String[] args) {
        String beGossanBasePath = null;
        try {
            beGossanBasePath = args[0];
        } catch (ArrayIndexOutOfBoundsException a) {
            System.out.println("Falta parámetro [0] BasePath de Be-gossan");
        }

        String beGossanUsername = null;
        try {
            beGossanUsername = args[1];
        } catch (ArrayIndexOutOfBoundsException a) {
            System.out.println("Falta parámetro [1] Username de Be-gossan");
        }

        String beGossanPassword = null;
        try {
            beGossanPassword = args[2];
        } catch (ArrayIndexOutOfBoundsException a) {
            System.out.println("Falta parámetro [2] Password de Be-gossan");
        }

        if (StringUtils.isNotBlank(beGossanBasePath) && StringUtils.isNotBlank(beGossanUsername) && StringUtils.isNotBlank(beGossanPassword)) {

            String nombreCdrToLoad = null;
            try {
                nombreCdrToLoad = args[3];
            } catch (ArrayIndexOutOfBoundsException a) {
                // No es obligatorio
            }

            new Cdrs(beGossanBasePath, beGossanUsername, beGossanPassword).importar(nombreCdrToLoad);
        }
    }
}
