package org.acme.spring.data.jpa;

import java.security.Principal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
@Path("/fruits")
public class FruitResource {

    @ConfigProperty(name = "oracle_url")
    String url;

    @ConfigProperty(name = "oracle_username")
    String username;

    @ConfigProperty(name = "oracle_password")
    String password;


    public AgroalDataSource produceDataSource() throws Exception {
        AgroalDataSourceConfigurationSupplier config = new AgroalDataSourceConfigurationSupplier()
                .connectionPoolConfiguration(cp -> cp
                        .connectionFactoryConfiguration(cf -> cf
                                .jdbcUrl(url)
                                .principal(new NamePrincipal(username))
                                .credential(password)
                                .connectionProviderClassName("oracle.jdbc.driver.OracleDriver")
                        )
                        .maxSize(10)
                        .minSize(1)
                        .initialSize(1)
                );

        return AgroalDataSource.from(config);
    }


    @GET
    @Produces("application/json")
    public String findAll() throws Exception {

        try (AgroalDataSource dataSource = produceDataSource()) {
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT banner FROM v$version WHERE banner LIKE 'Oracle Database%'")) {

                while (rs.next()) {
                    return  rs.getString(1);
                }
            }
        }


        return null;
    }

}
