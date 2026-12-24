package com.sprint.mission.discodeit.entity.listener;

import com.sprint.mission.discodeit.exception.binarycontent.StorageTransactionRequiredException;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.PostRemove;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

// BinaryContent 엔티티의 삭제 이벤트를 감지하고 실제 파일 삭제를 처리한다.
@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentEntityListener {

    private final BinaryContentStorage binaryContentStorage;

    // BinaryContent 엔티티가 삭제될 때 호출된다.
    @PostRemove
    public void postRemove(BinaryContent binaryContent) {

        // 1. 삭제된 BinaryContent의 ID를 가져온다.
        UUID binaryContentId = binaryContent.getId();

        // 2. 트랜잭션 및 동기화 활성화 여부를 확인한다.
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new StorageTransactionRequiredException();
        }

        // 3. 트랜잭션 커밋 이후 실행할 작업을 등록한다.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        try {
                            // 4. 트랜잭션 커밋 성공 후 실제 파일을 삭제한다.
                            binaryContentStorage.delete(binaryContentId);

                            log.info(
                                    "바이너리 파일 삭제 처리 완료: {}",
                                    binaryContentId
                            );

                        } catch (RuntimeException exception) {
                            log.error(
                                    "바이너리 파일 삭제 실패: {}",
                                    binaryContentId,
                                    exception
                            );
                        }
                    }
                }
        );
    }
}
