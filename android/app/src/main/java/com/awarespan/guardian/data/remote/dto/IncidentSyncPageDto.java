package com.awarespan.guardian.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** Cursor-based incident delta page returned by GET /api/v1/incidents/sync. */
public class IncidentSyncPageDto {
    @SerializedName("items") public List<IncidentDto> items;
    @SerializedName("nextCursor") public String nextCursor;
    @SerializedName("hasMore") public boolean hasMore;
}
