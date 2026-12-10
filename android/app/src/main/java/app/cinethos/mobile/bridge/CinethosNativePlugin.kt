²×hº×.¶Ø^•«-ãM4¡ýúãÊ×¬", JSObject()
                            .put("schemaVersion", 1)
                            .put("updatedAt", "")
                            .put("entries", JSObject()))
                        .put("exportedAt", Instant.now().toString())
                    val data = JSObject()
                        .put("bridgeVersion", BridgeContract.VERSION)
                        .put("json", emptyDocument.toString())
                        .put("profileCount", 0)
                        .put("itemCount", 0)
                    activity.runOnUiThread {
                        call.resolve(BridgeContract.success(data, requestId))
                    }
                    return@launch
                }

                val bundles = snapshot.profiles.map { profile ->
                    ProfileBundle(
                        profile = profile,
                        items = snapshot.items.filter { it.profileId == profile.profileId },
                        favoriteActors = snapshot.favoriteActors.filter { it.profileId == profile.profileId },
                        tombstones = snapshot.tombstones.filter { it.profileId == profile.profileId }
                    )
                }
                val bundledItemCount = bundles.sumOf { it.items.size }
                val bundledActorCount = bundles.sumOf { it.favoriteActors.size }
                val bundledTombstoneCount = bundles.sumOf { it.tombstones.size }
                if (
                    bundledItemCount != snapshot.items.size ||
                    bundledActorCount != snapshot.favoriteActors.size ||
                    bundledTombstoneCount != snapshot.tombstones.size
                ) {
                    throw IllegalStateException("Room contains records without a matching profile; refusing an incomplete snapshot.")
                }
                val document = CinethosBackupCodec.encode(
                    profiles = bundles,
                    activeProfileId = snapshot.activeProfileId,
                    cinemaKunye = snapshot.cinemaKunye,
                    metadata = snapshot.metadata,
                    nowIso = Instant.now().toString()
                )
                val data = JSObject()
                    .put("bridgeVersion", BridgeContract.VERSION)
                    .put("json", document)
                    .put("profileCount", bundles.size)
                    .put("itemCount", snapshot.items.size)
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(data, requestId))
                }
            } catch (_: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "SNAPSHOT_EXPORT_FAILED",
                        message = "Native data snapshot could not be created.",
                        retryable = true,
                        requestId = requestId
                    ))
                }
            }
        }
    }
}
