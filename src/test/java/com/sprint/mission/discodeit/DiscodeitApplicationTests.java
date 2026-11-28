package com.sprint.mission.discodeit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "discodeit.repository.file-directory=${java.io.tmpdir}/discodeit-context-test-${random.uuid}")
class DiscodeitApplicationTests {

	@Test
	void contextLoads() {
	}

}
