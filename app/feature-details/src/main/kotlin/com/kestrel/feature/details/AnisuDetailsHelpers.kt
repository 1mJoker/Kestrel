// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import com.kestrel.domain.model.MediaDetails

/**
 * Fills gaps of the provider/addon details with the TMDB-enriched copy for the Anisu Glass
 * details page. Existing provider data always wins; TMDB only supplies what is missing.
 */
internal fun mergeTmdbFallback(base: MediaDetails, tmdb: MediaDetails?): MediaDetails {
    if (tmdb == null || tmdb.id != base.id) return base
    return base.copy(
        logoUrl = base.logoUrl ?: tmdb.logoUrl,
        backdropUrl = base.backdropUrl ?: tmdb.backdropUrl,
        director = base.director ?: tmdb.director,
        actors = base.actors.ifEmpty { tmdb.actors },
        trailers = base.trailers.ifEmpty { tmdb.trailers },
        recommendations = base.recommendations.ifEmpty { tmdb.recommendations }
    )
}
