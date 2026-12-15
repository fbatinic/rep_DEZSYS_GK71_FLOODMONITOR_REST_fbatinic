package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.grpc;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        prefix = "grpc.server",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
public class GrpcServerConfiguration {

    @Bean(initMethod = "start", destroyMethod = "shutdown")
    public Server grpcServer(
            FloodMonitorGrpcService service,
            @Value("${grpc.server.port:9090}") int port) {

        return ServerBuilder.forPort(port)
                .addService(service)
                .build();
    }
}