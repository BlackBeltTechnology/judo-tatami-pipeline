package hu.blackbelt.judo.pipeline.plugin;

/*-
 * #%L
 * Judo :: Pipeline :: Maven :: Plugin
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.repository.RemoteRepository;
import org.eclipse.aether.resolution.ArtifactRequest;
import org.eclipse.aether.resolution.ArtifactResolutionException;
import org.eclipse.aether.resolution.ArtifactResult;

import java.io.*;
import java.util.List;

/**
 * Resolves artifact references to local files.
 * <p>
 * Supports:
 * <ul>
 *   <li>Local file paths — returned directly</li>
 *   <li>{@code mvn:groupId:artifactId:version} — resolved via Aether</li>
 *   <li>{@code mvn:groupId:artifactId:version!path/inside.jar} — resolved and extracted</li>
 * </ul>
 */
public class MavenArtifactResolver {

    private static final int BUFFER_SIZE = 4096;

    private final RepositorySystem repoSystem;
    private final RepositorySystemSession repoSession;
    private final List<RemoteRepository> repositories;

    public MavenArtifactResolver(RepositorySystem repoSystem, RepositorySystemSession repoSession,
                                 List<RemoteRepository> repositories) {
        this.repoSystem = repoSystem;
        this.repoSession = repoSession;
        this.repositories = repositories;
    }

    /**
     * Resolves a URL to a local file.
     *
     * @param url file path or {@code mvn:} URI (optionally with {@code !subpath})
     * @return the resolved local file
     * @throws IOException if resolution or extraction fails
     */
    public File resolve(String url) throws IOException {
        if (url.startsWith("mvn:")) {
            String mvnUrl = url;
            String subPath = "";
            if (mvnUrl.contains("!")) {
                subPath = mvnUrl.substring(mvnUrl.lastIndexOf("!") + 1);
                mvnUrl = mvnUrl.substring(0, mvnUrl.lastIndexOf("!"));
            }

            File artifactFile = resolveArtifact(mvnUrl);

            if (subPath.isEmpty()) {
                return artifactFile;
            } else {
                File extracted = extractFromArchive(artifactFile, subPath);
                if (extracted == null || !extracted.exists()) {
                    throw new IOException("File " + subPath + " not found in " + artifactFile.getAbsolutePath());
                }
                return extracted;
            }
        } else {
            File file = new File(url);
            if (!file.exists()) {
                throw new IOException("File not found: " + url);
            }
            return file;
        }
    }

    private File resolveArtifact(String mvnUrl) throws IOException {
        try {
            org.eclipse.aether.artifact.Artifact artifact = new DefaultArtifact(mvnUrl.substring(4));
            ArtifactRequest request = new ArtifactRequest()
                    .setRepositories(repositories)
                    .setArtifact(artifact);
            ArtifactResult result = repoSystem.resolveArtifact(repoSession, request);
            File file = result.getArtifact().getFile();
            if (file == null || !file.exists()) {
                throw new IOException("Artifact resolved but file not found: " + mvnUrl);
            }
            return file;
        } catch (ArtifactResolutionException e) {
            throw new IOException("Could not resolve artifact: " + mvnUrl, e);
        }
    }

    static File extractFromArchive(File archive, String path) throws IOException {
        String name = archive.getName().toLowerCase();
        try (InputStream fis = new FileInputStream(archive)) {
            ArchiveInputStream ais;
            if (name.endsWith(".tgz") || name.endsWith(".tar.gz")) {
                ais = new TarArchiveInputStream(new GzipCompressorInputStream(fis));
            } else if (name.endsWith(".zip") || name.endsWith(".jar")) {
                ais = new ZipArchiveInputStream(fis);
            } else if (name.endsWith(".bz2") || name.endsWith(".tar.bzip2")) {
                ais = new TarArchiveInputStream(new BZip2CompressorInputStream(fis));
            } else {
                throw new IOException("Unsupported archive format: " + archive.getName());
            }

            try (ais) {
                ArchiveEntry entry;
                while ((entry = ais.getNextEntry()) != null) {
                    if (!entry.isDirectory() && entry.getName().equals(path)) {
                        File outFile = File.createTempFile("artifact_", "_" + path.replace("/", "_"));
                        outFile.deleteOnExit();
                        try (BufferedOutputStream dest = new BufferedOutputStream(new FileOutputStream(outFile), BUFFER_SIZE)) {
                            byte[] data = new byte[BUFFER_SIZE];
                            int count;
                            while ((count = ais.read(data, 0, BUFFER_SIZE)) != -1) {
                                dest.write(data, 0, count);
                            }
                        }
                        return outFile;
                    }
                }
            }
        }
        return null;
    }
}
