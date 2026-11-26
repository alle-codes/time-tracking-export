package com.timetrackingexport;

import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.Properties;
import java.util.SortedMap;
import java.util.TreeMap;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ExportFormatTest
{
	private static SortedMap<String, String> values(String... keysAndValues)
	{
		SortedMap<String, String> map = new TreeMap<>();
		for (int i = 0; i < keysAndValues.length; i += 2)
		{
			map.put(keysAndValues[i], keysAndValues[i + 1]);
		}
		return map;
	}

	private static Properties load(String text) throws IOException
	{
		Properties properties = new Properties();
		properties.load(new StringReader(text));
		return properties;
	}

	@Test
	public void usesTheSameKeysAsRuneLitesConfig() throws IOException
	{
		ProfileExport profile = new ProfileExport("rsprofile.AbCd1234", "Zezima", "STANDARD", values(
			"11062.4774", "32:1700000000",
			"11062.4774.compost", "ULTRACOMPOST",
			"birdhouse.1626", "24:1700000100",
			"autoweed", "2"));

		String text = ExportFormat.render(Collections.singletonList(profile));
		assertTrue(text.startsWith(ExportFormat.HEADER));
		// the separator inside a patch value is escaped, exactly as RuneLite writes it
		assertTrue(text.contains("timetracking.rsprofile.AbCd1234.11062.4774=32\\:1700000000\n"));

		Properties properties = load(text);
		assertEquals(6, properties.size());
		assertEquals("Zezima", properties.getProperty("rsprofile.rsprofile.AbCd1234.displayName"));
		assertEquals("STANDARD", properties.getProperty("rsprofile.rsprofile.AbCd1234.type"));
		assertEquals("32:1700000000", properties.getProperty("timetracking.rsprofile.AbCd1234.11062.4774"));
		assertEquals("ULTRACOMPOST", properties.getProperty("timetracking.rsprofile.AbCd1234.11062.4774.compost"));
		assertEquals("24:1700000100", properties.getProperty("timetracking.rsprofile.AbCd1234.birdhouse.1626"));
		assertEquals("2", properties.getProperty("timetracking.rsprofile.AbCd1234.autoweed"));
	}

	@Test
	public void awkwardTextSurvivesARoundTrip() throws IOException
	{
		String name = " Iron = Mán: #1! \\ \t";
		ProfileExport profile = new ProfileExport("rsprofile.x_Y-z0123", name, null, values("odd key", " leading space", "empty", ""));

		Properties properties = load(ExportFormat.render(Collections.singletonList(profile)));
		assertEquals(name, properties.getProperty("rsprofile.rsprofile.x_Y-z0123.displayName"));
		assertEquals(" leading space", properties.getProperty("timetracking.rsprofile.x_Y-z0123.odd key"));
		assertEquals("", properties.getProperty("timetracking.rsprofile.x_Y-z0123.empty"));
		assertFalse(properties.containsKey("rsprofile.rsprofile.x_Y-z0123.type"));
	}

	@Test
	public void sameDataAlwaysRendersTheSameText()
	{
		ProfileExport a = new ProfileExport("rsprofile.aaaaaaaa", "A", "STANDARD", values("2.2", "1:1", "1.1", "1:1"));
		ProfileExport b = new ProfileExport("rsprofile.bbbbbbbb", "B", "STANDARD", values("1.1", "1:1"));

		String forwards = ExportFormat.render(Arrays.asList(a, b));
		assertEquals(forwards, ExportFormat.render(Arrays.asList(b, a)));
		assertTrue(forwards.indexOf("aaaaaaaa.1.1") < forwards.indexOf("aaaaaaaa.2.2"));
		assertTrue(forwards.indexOf("aaaaaaaa") < forwards.indexOf("bbbbbbbb"));
		assertEquals(ExportFormat.HEADER, ExportFormat.render(Collections.emptyList()));
	}
}
