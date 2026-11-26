package com.timetrackingexport;

import java.util.SortedMap;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * One RuneScape profile's Time Tracking data, ready to be written out.
 */
@Value
class ProfileExport
{
	/**
	 * The profile's config key, e.g. {@code rsprofile.AbCd1234}
	 */
	String key;

	@Nullable
	String displayName;

	/**
	 * The profile type's name, e.g. {@code STANDARD}
	 */
	@Nullable
	String type;

	/**
	 * Time Tracking's values for this profile, by config key (e.g. {@code 11062.4774} to {@code 32:1700000000})
	 */
	SortedMap<String, String> values;
}
