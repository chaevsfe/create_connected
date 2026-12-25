package com.hlysine.create_connected.mixin.nestedschematics;

import com.hlysine.create_connected.CreateConnected;
import com.hlysine.create_connected.config.CServer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.schematics.ServerSchematicLoader;
import com.zurrtum.create.foundation.utility.CreatePaths;
import com.zurrtum.create.foundation.utility.FilesHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Mixin(ServerSchematicLoader.class)
public abstract class ServerSchematicLoaderMixin {

    @Unique
    private void deleteEmptyFolders(Path playerPath, Path deletedFile) {
        Path root = playerPath.normalize();
        Path folder = deletedFile.normalize().getParent();
        try {
            while (folder != null && folder.startsWith(root) && !folder.equals(root)) {
                if (Files.isDirectory(folder)) {
                    try (Stream<Path> paths = Files.list(folder)) {
                        if (paths.findAny().isPresent())
                            return;
                    }
                    Files.delete(folder);
                }
                folder = folder.getParent();
            }
        } catch (IOException e) {
            CreateConnected.LOGGER.warn("Could not delete the empty schematic folder {}", folder, e);
        }
    }

    @Inject(
            at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/content/schematics/ServerSchematicLoader;validateSchematicSizeOnServer(Lnet/minecraft/server/level/ServerPlayer;J)Z"),
            method = "handleNewUpload(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;JLnet/minecraft/core/BlockPos;)V",
            cancellable = true
    )
    private void validateNesting(ServerPlayer player,
                                 String schematic,
                                 long size,
                                 BlockPos pos,
                                 CallbackInfo ci,
                                 @Local(ordinal = 2) String playerSchematicId) {
        Path schematicPath = Path.of(schematic);
        if (schematicPath.getNameCount() - 1 > CServer.SchematicsNestingDepth.get()) {
            CreateConnected.LOGGER.warn("Attempted Schematic Upload with too many nested folders: " + playerSchematicId);
            ci.cancel();
        }
    }

    @ModifyExpressionValue(
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;count()J"),
            method = "handleNewUpload(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;JLnet/minecraft/core/BlockPos;)V"
    )
    private long countNestedFiles(long original,
                                  @Local(ordinal = 1) Path playerPath) throws IOException {
        try (Stream<Path> list = Files.walk(playerPath)) {
            return list.filter(x -> !Files.isDirectory(x)).count();
        }
    }

    @ModifyExpressionValue(
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;list(Ljava/nio/file/Path;)Ljava/util/stream/Stream;"),
            slice = @Slice(
                    from = @At(value = "FIELD", target = "Lcom/zurrtum/create/infrastructure/config/CSchematics;maxSchematics:Lcom/zurrtum/create/catnip/config/ConfigBase$ConfigInt;"),
                    to = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;")
            ),
            method = "handleNewUpload(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;JLnet/minecraft/core/BlockPos;)V"
    )
    private Stream<Path> listNestedFiles(Stream<Path> original,
                                         @Local(ordinal = 1) Path playerPath) throws IOException {
        original.close();
        return Files.walk(playerPath);
    }

    @WrapOperation(
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;deleteIfExists(Ljava/nio/file/Path;)Z"),
            method = "handleNewUpload(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;JLnet/minecraft/core/BlockPos;)V"
    )
    private boolean deleteEmptyFolders(Path path, Operation<Boolean> original,
                                       @Local(ordinal = 1) Path playerPath) {
        boolean result = original.call(path);
        if (result)
            deleteEmptyFolders(playerPath, path);
        return result;
    }

    @WrapOperation(
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;newOutputStream(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/io/OutputStream;"),
            method = "handleNewUpload(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;JLnet/minecraft/core/BlockPos;)V"
    )
    private OutputStream createNestedFolders(Path path, OpenOption[] options, Operation<OutputStream> original) {
        FilesHelper.createFolderIfMissing(path.getParent());
        return original.call(path, options);
    }

    @Inject(
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;deleteIfExists(Ljava/nio/file/Path;)Z", shift = At.Shift.AFTER),
            method = "cancelUpload(Ljava/lang/String;)V"
    )
    private void deleteEmptyFolders(String playerSchematicId,
                                    CallbackInfo ci) {
        Path uploaded = CreatePaths.UPLOADED_SCHEMATICS_DIR;
        deleteEmptyFolders(uploaded.resolve(playerSchematicId.split("/", 2)[0]), uploaded.resolve(playerSchematicId));
    }

    @Inject(
            at = @At(value = "INVOKE", target = "Ljava/lang/String;endsWith(Ljava/lang/String;)Z"),
            method = "handleInstantSchematic(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)V",
            cancellable = true
    )
    private void validateNesting(ServerPlayer player,
                                 String schematic,
                                 Level world,
                                 BlockPos pos,
                                 BlockPos bounds,
                                 CallbackInfo ci,
                                 @Local(ordinal = 2) String playerSchematicId) {
        Path schematicPath = Path.of(schematic);
        if (schematicPath.getNameCount() - 1 > CServer.SchematicsNestingDepth.get()) {
            CreateConnected.LOGGER.warn("Attempted Instant Schematic with too many nested folders: " + playerSchematicId);
            ci.cancel();
        }
    }

    @ModifyExpressionValue(
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"),
            method = "tryDeleteOldestSchematic(Ljava/nio/file/Path;)Z"
    )
    private List<Path> countNestedFiles(List<Path> original,
                                        @Local(ordinal = 0) Path dir) throws IOException {
        try (Stream<Path> list = Files.walk(dir)) {
            return list.filter(x -> !Files.isDirectory(x)).collect(Collectors.toList());
        }
    }

    @Inject(
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;delete(Ljava/nio/file/Path;)V", shift = At.Shift.AFTER),
            method = "tryDeleteOldestSchematic(Ljava/nio/file/Path;)Z"
    )
    private void deleteEmptyFolders(Path dir,
                                    CallbackInfoReturnable<Boolean> cir,
                                    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
                                    @Local(ordinal = 0) Optional<Path> oldest) {
        if (oldest.isPresent()) {
            deleteEmptyFolders(dir, oldest.get());
        }
    }
}
