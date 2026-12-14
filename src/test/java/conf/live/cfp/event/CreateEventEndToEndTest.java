package conf.live.cfp.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class CreateEventEndToEndTest {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void should_create_then_list_an_event() throws Exception {
		var created = mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Devoxx France 2027", "date": "2027-04-15", "cfpDeadline": "2027-01-31"}
				""").exchange();

		assertThat(created).hasStatus(HttpStatus.CREATED);
		String id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		var listed = mvc.get().uri("/events").exchange();

		assertThat(listed).hasStatusOk();
		assertThat(listed.getResponse().getContentAsString()).contains(id).contains("Devoxx France 2027");
	}
}
