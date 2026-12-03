package br.com.dermacrm.prontuario.adapter;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * S3 (RustFS no local). Com endpoint próprio usa path style, que o RustFS e o MinIO exigem; sem
 * endpoint, fala com a AWS e as credenciais vêm do papel da máquina.
 */
@Component
@EnableConfigurationProperties(PropriedadesDeArquivos.class)
class ArmazenamentoS3 implements ArmazenamentoDeArquivos {

    private static final Logger log = LoggerFactory.getLogger(ArmazenamentoS3.class);

    private final PropriedadesDeArquivos props;
    private final S3Client cliente;
    private final S3Presigner assinador;
    private volatile boolean bucketConferido;

    ArmazenamentoS3(PropriedadesDeArquivos props) {
        this.props = props;
        AwsCredentialsProvider credenciais = props.accessKey() == null || props.accessKey().isBlank()
                ? DefaultCredentialsProvider.builder().build()
                : StaticCredentialsProvider.create(AwsBasicCredentials.create(props.accessKey(), props.secretKey()));
        S3Configuration pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();
        var c = S3Client.builder().region(Region.of(props.regiao())).credentialsProvider(credenciais);
        var p = S3Presigner.builder().region(Region.of(props.regiao())).credentialsProvider(credenciais);
        if (temTexto(props.endpoint())) {
            c.endpointOverride(URI.create(props.endpoint())).serviceConfiguration(pathStyle);
            p.serviceConfiguration(pathStyle).endpointOverride(URI.create(temTexto(props.endpointPublico())
                    ? props.endpointPublico()
                    : props.endpoint()));
        }
        this.cliente = c.build();
        this.assinador = p.build();
    }

    @Override
    public void guardar(String chave, byte[] conteudo, String tipoConteudo) {
        garantirBucket();
        var pedido = software.amazon.awssdk.services.s3.model.PutObjectRequest.builder().bucket(props.bucket()).key(
                chave).contentType(tipoConteudo);
        if (!temTexto(props.endpoint())) {
            pedido.serverSideEncryption(ServerSideEncryption.AES256);
        }
        cliente.putObject(pedido.build(), RequestBody.fromBytes(conteudo));
    }

    @Override
    public String urlTemporaria(String chave) {
        return assinador.presignGetObject(r -> r.signatureDuration(props.validadeUrl()).getObjectRequest(g -> g
                .bucket(props.bucket()).key(chave))).url().toString();
    }

    @Override
    public String urlDeDownload(String chave, String nomeDoArquivo, String tipoConteudo) {
        return assinador.presignGetObject(r -> r.signatureDuration(props.validadeUrl()).getObjectRequest(g -> g
                .bucket(props.bucket()).key(chave).responseContentType(tipoConteudo).responseContentDisposition(
                        "attachment; filename=\"" + nomeDoArquivo + "\"")))
                .url().toString();
    }

    @Override
    public byte[] ler(String chave) {
        return cliente.getObjectAsBytes(r -> r.bucket(props.bucket()).key(chave)).asByteArray();
    }

    @Override
    public java.util.List<Objeto> listar(String prefixo) {
        var objetos = new java.util.ArrayList<Objeto>();
        cliente.listObjectsV2Paginator(r -> r.bucket(props.bucket()).prefix(prefixo)).contents().forEach(
                o -> objetos.add(new Objeto(o.key(), o.size(), o.lastModified())));
        return objetos;
    }

    @Override
    public void remover(String chave) {
        cliente.deleteObject(r -> r.bucket(props.bucket()).key(chave));
    }

    /** Só em teste e no local: cria o bucket privado se faltar. Em produção ele vem do Terraform. */
    private void garantirBucket() {
        if (!props.criarBucket() || bucketConferido) {
            return;
        }
        try {
            cliente.headBucket(r -> r.bucket(props.bucket()));
        } catch (NoSuchBucketException e) {
            cliente.createBucket(r -> r.bucket(props.bucket()));
            log.info("Bucket {} criado", props.bucket());
        } catch (software.amazon.awssdk.services.s3.model.S3Exception e) {
            if (e.statusCode() != 404) {
                throw e;
            }
            cliente.createBucket(r -> r.bucket(props.bucket()));
        }
        bucketConferido = true;
    }

    private static boolean temTexto(String s) {
        return s != null && !s.isBlank();
    }
}
