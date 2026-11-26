package com.timetrackingexport;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Renders Time Tracking data as a Java properties file that uses the same keys as RuneLite's
 * own profile config, so anything that can read one can read the other:
 *
 * <pre>
 * rsprofile.rsprofile.AbCd1234.displayName=Zezima
 * rsprofile.rsprofile.AbCd1234.type=STANDARD
 * timetracking.rsprofile.AbCd1234.11062.4774=32\:1700000000
 * </pre>
 *
 * The output is sorted, so the same data always renders to the same text.
 */
final class ExportFormat
{
	static final String TIME_TRACKING_GROUP = "timetracking";
	static final String RSPROFILE_GROUP = "rsprofile";

	static final String HEADER =
		"# Time Tracking plugin data, written by the Time Tracking Export plugin.\n" +
		"# Keys match RuneLite's own config: timetracking.<profile>.<key>=<value>\n";

	private ExportFormat()
	{
	}

	static String render(Collection<ProfileExport> profiles)
	{
		List<ProfileExport> sorted = new ArrayList<>(profiles);
		sorted.sort(Comparator.comparing(ProfileExport::getKey));

		StringBuilder out = new StringBuilder(HEADER);
		for (ProfileExport profile : sorted)
		{
			String profileKey = RSPROFILE_GROUP + '.' + profile.getKey();
			if (profile.getDisplayName() != null)
			{
				line(out, profileKey + ".displayName", profile.getDisplayName());
			}
			if (profile.getType() != null)
			{
				line(out, profileKey + ".type", profile.getType());
			}

			String prefix = TIME_TRACKING_GROUP + '.' + profile.getKey() + '.';
			for (Map.Entry<String, String> entry : profile.getValues().entrySet())
			{
				line(out, prefix + entry.getKey(), entry.getValue());
			}
		}
		return out.toString();
	}

	private static void line(StringBuilder out, String key, String value)
	{
		escape(out, key, true);
		out.append('=');
		escape(out, value, false);
		out.append('\n');
	}

	/**
	 * Escapes text the way {@link java.util.Properties#store} does, so {@link java.util.Properties#load}
	 * reads back exactly what was written.
	 */
	private static void escape(StringBuilder out, String text, boolean isKey)
	{
		for (int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);
			switch (c)
			{
				case ' ':
					// a space ends a key, and leading spaces of a value are skipped
					if (isKey || i == 0)
					{
						out.append('\\');
					}
					out.append(' ');
					break;
				case '\t':
					out.append("\\t");
					break;
				case '\n':
					out.append("\\n");
					break;
				case '\r':
					out.append("\\r");
					break;
				case '\f':
					out.append("\\f");
					break;
				case '\\':
				case '=':
				case ':':
				case '#':
				case '!':
					out.append('\\').append(c);
					break;
				default:
					if (c < 0x20 || c > 0x7e)
					{
						out.append(String.format("\\u%04x", (int) c));
					}
					else
					{
						out.append(c);
					}
			}
		}
	}
}
