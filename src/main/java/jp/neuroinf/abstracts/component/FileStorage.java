package jp.neuroinf.abstracts.component;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import jp.neuroinf.abstracts.core.AppException;
import jp.neuroinf.abstracts.core.AppException.Reason;

/**
 * Stores uploaded files (banners and figures) named by the uuid of their database row, keeping the files in step
 * with the database transaction: written files are removed again if the transaction rolls back, and files are
 * deleted only after the transaction commits.
 */
@Component
public class FileStorage {

  private static final Logger LOGGER = LoggerFactory.getLogger(FileStorage.class);

  public byte[] read(String directory, String name) throws IOException {
    return Files.readAllBytes(new File(directory, name).toPath());
  }

  public void write(String directory, String name, InputStreamSource file) throws AppException {
    final File target = new File(directory, name);
    try (InputStream inputStream = file.getInputStream()) {
      Files.createDirectories(target.getParentFile().toPath());
      Files.copy(inputStream, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      LOGGER.error("Failed to save the file {}", target, e);
      throw new AppException(Reason.FAILED, "Failed to save the file", e);
    }
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCompletion(int status) {
          if (status != STATUS_COMMITTED) {
            deleteNow(target);
          }
        }
      });
    }
  }

  public void delete(String directory, String name) {
    final File target = new File(directory, name);
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          deleteNow(target);
        }
      });
    } else {
      deleteNow(target);
    }
  }

  private void deleteNow(File target) {
    if (target.exists() && !target.delete()) {
      LOGGER.warn("Failed to delete the file {}", target);
    }
  }

}
