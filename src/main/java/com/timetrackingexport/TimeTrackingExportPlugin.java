package com.timetrackingexport;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Filepath;

/**
 * Mirrors the Time Tracking plugin's per-account data (farming patches, bird houses and the
 * settings needed to interpret them) to a file as it changes.
 *
 * RuneLite keeps this data in memory and only saves it to its own config file every few minutes,
 * which is too slow for a timer shown outside the client. This plugin reads nothing from the game
 * itself: it copies what Time Tracking has already recorded.
 */
@Slf4j
@PluginDescriptor(
	name = "Time Tracking Export",
	description = "Writes the Time Tracking plugin's farming patch and bird house data to a local file as it changes, for external timer tools",
	tags = {"farming", "birdhouse", "timers", "export", "file", "time tracking"},
	internalName = "time-tracking-export"
)
public class TimeTrackingExportPlugin extends Plugin
{
	static final String FILE_NAME = "timetracking.properties";

	/**
	 * How long to wait after a change before writing, so the several values that change together
	 * when a patch is planted or harvested go out in one write.
	 */
	private static final long WRITE_DELAY_MS = 1000;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ScheduledExecutorService executor;

	private ScheduledFuture<?> pendingWrite;

	/**
	 * What the file currently holds, to skip writes that would change nothing.
	 * Only used on the executor thread.
	 */
	private String lastWritten;

	@Override
	protected void startUp()
	{
		scheduleWrite(0);
	}

	@Override
	protected void shutDown()
	{
		synchronized (this)
		{
			if (pendingWrite != null)
			{
				pendingWrite.cancel(false);
				pendingWrite = null;
			}
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		// Time Tracking stores per-account data under a RuneScape profile. Its own settings
		// (no profile) say nothing about patches, so they don't trigger a write.
		boolean trackedData = ExportFormat.TIME_TRACKING_GROUP.equals(event.getGroup()) && event.getProfile() != null;
		// A new account, or a renamed one
		boolean profileInfo = ExportFormat.RSPROFILE_GROUP.equals(event.getGroup());
		if (trackedData || profileInfo)
		{
			scheduleWrite(WRITE_DELAY_MS);
		}
	}

	private synchronized void scheduleWrite(long delayMs)
	{
		if (pendingWrite == null)
		{
			pendingWrite = executor.schedule(this::export, delayMs, TimeUnit.MILLISECONDS);
		}
	}

	/**
	 * Runs on the executor, never on the client thread.
	 */
	private void export()
	{
		synchronized (this)
		{
			// From here on a change schedules a new write, since this one may already have read past it.
			pendingWrite = null;
		}

		try
		{
			String content = ExportFormat.render(collect());
			if (content.equals(lastWritten))
			{
				return;
			}

			Filepath directory = getPluginDirectory();
			directory.createDirectories();
			write(directory, content);
			lastWritten = content;
			log.debug("Exported time tracking data ({} characters)", content.length());
		}
		catch (IOException | RuntimeException ex)
		{
			log.warn("Unable to export time tracking data", ex);
		}
	}

	/**
	 * Writes to a temporary file and moves it into place, so a reader never sees half a file.
	 */
	private static void write(Filepath directory, String content) throws IOException
	{
		Filepath target = directory.joinSegment(FILE_NAME);
		Filepath temp = directory.createTempFile("timetracking", ".tmp");
		try
		{
			temp.write(content);
			try
			{
				temp.moveTo(target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			}
			catch (AtomicMoveNotSupportedException ex)
			{
				temp.moveTo(target, StandardCopyOption.REPLACE_EXISTING);
			}
		}
		finally
		{
			temp.deleteIfExists();
		}
	}

	private List<ProfileExport> collect()
	{
		List<ProfileExport> profiles = new ArrayList<>();
		for (RuneScapeProfile profile : configManager.getRSProfiles())
		{
			String profileKey = profile.getKey();
			SortedMap<String, String> values = new TreeMap<>();
			for (String key : configManager.getRSProfileConfigurationKeys(ExportFormat.TIME_TRACKING_GROUP, profileKey, ""))
			{
				String value = configManager.getConfiguration(ExportFormat.TIME_TRACKING_GROUP, profileKey, key);
				if (value != null)
				{
					values.put(key, value);
				}
			}

			if (!values.isEmpty())
			{
				String type = profile.getType() == null ? null : profile.getType().name();
				profiles.add(new ProfileExport(profileKey, profile.getDisplayName(), type, values));
			}
		}
		return profiles;
	}
}
