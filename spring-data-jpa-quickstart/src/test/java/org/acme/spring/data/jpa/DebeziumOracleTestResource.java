/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.acme.spring.data.jpa;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.eclipse.microprofile.config.ConfigProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.OracleContainer;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class DebeziumOracleTestResource implements QuarkusTestResourceLifecycleManager {
    private static final Logger LOG = LoggerFactory.getLogger(DebeziumOracleTestResource.class);
    public static final String DB_USERNAME = "oracleUser";
    public static final String DB_PASSWORD = "changeit";
    private static final String ORACLE_IMAGE = ConfigProvider.getConfig().getValue("oracle-debezium.container.image",
            String.class);
    private static final int DB_PORT = 1521;
    private Path historyFile;
    protected OracleContainer container;

    protected OracleContainer createContainer() {
        DockerImageName imageName = DockerImageName.parse(ORACLE_IMAGE)
                .asCompatibleSubstituteFor("gvenzl/oracle-xe");
        return new OracleContainer(imageName)
                .withUsername(DB_USERNAME)
                .withPassword(DB_PASSWORD)
                .withDatabaseName("oracle")
                .withCopyFileToContainer(
                        MountableFile.forClasspathResource("initOraclePermissions.sql"),
                        "/docker-entrypoint-initdb.d/init.sql")
                .withInitScript("initOracle.sql");
//                        .withLogConsumer(new Slf4jLogConsumer(LOG));
    }

    @Override
    public Map<String, String> start() {
        try {
//            storeFile = Files.createTempFile(getClass().getSimpleName() + "-store-", "");
//
            container = createContainer();

            container.start();

            Map<String, String> map = new HashMap<>(Map.of(
                    "oracle_host", container.getHost(),
                    "oracle_port", container.getMappedPort(getPort()) + "",
//                    type.getPropertyOffsetFileName(), storeFile.toString(),
                    "quarkus.datasource.jdbc.url", getJdbcUrl()));

            if (getUsername() != null) {
                map.put("quarkus.datasource.username", getUsername());
                map.put("quarkus.datasource.password", getPassword());
            }

            return map;

        } catch (Exception e) {
            LOG.error("Container does not start", e);
            throw new RuntimeException(e);
        }
    }


    @Override
    public void stop() {

        try {
            if (container != null) {
                container.stop();
            }
        } catch (Exception e) {
            // ignored
        }
    }

    protected String getJdbcUrl() {
        return "jdbc:oracle:thin:%s/%s@%s:%d/%s".formatted(DB_USERNAME, DB_PASSWORD, container.getHost(),
                container.getMappedPort(DB_PORT), "oracle");
    }

    protected String getUsername() {
        return DB_USERNAME;
    }

    protected String getPassword() {
        return DB_PASSWORD;
    }

    protected int getPort() {
        return DB_PORT;
    }
}
