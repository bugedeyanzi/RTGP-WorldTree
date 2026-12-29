package rtgpworldtree;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import net.celestiald.cavebiomes.api.WorldHeightAPI;

/**
 * /rtgwt locate —— 打印世界树坐标
 * /rtgwt tp     —— 传送到世界树旁（权限 2）
 */
public class CommandRTGWT extends CommandBase {

    @Override
    public String getName() {
        return "rtgwt";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/rtgwt <locate|tp>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {

        final World world = sender.getEntityWorld();

        if (world == null || world.provider.getDimension() != 0) {
            throw new CommandException("rtgwt: only works in the Overworld.");
        }

        final String sub = args.length == 0 ? "locate" : args[0].toLowerCase();

        if ("locate".equals(sub)) {
            final int[] c = WorldTreeGenerator.treeCenter(world);
            sender.sendMessage(new TextComponentString(
                String.format("[RTGP-WT] World Tree: x=%d, z=%d (distance from spawn: %d)", c[0], c[1], RTGPWorldTree.distance)));
            return;
        }

        if ("tp".equals(sub)) {
            if (!sender.canUseCommand(2, "rtgwt.tp")) {
                throw new CommandException("rtgwt tp needs permission level 2 (enable cheats in single player / OP on a server).");
            }
            if (!(sender instanceof EntityPlayerMP)) {
                throw new CommandException("rtgwt tp can only be used by a player.");
            }
            final int[] c = WorldTreeGenerator.treeCenter(world);
            final int tx = c[0] + 32;
            final int tz = c[1];
            final int ty = surfaceY(world, tx, tz);
            final EntityPlayerMP player = (EntityPlayerMP) sender;
            player.setPositionAndUpdate(tx + 0.5, ty + 1.0, tz + 0.5);
            sender.sendMessage(new TextComponentString(
                String.format("[RTGP-WT] Teleported next to the World Tree: x=%d, y=%d, z=%d", tx, ty, tz)));
            return;
        }

        throw new CommandException(getUsage(sender));
    }

    private static int surfaceY(World world, int x, int z) {
        final Chunk chunk = world.getChunk(x >> 4, z >> 4);
        final int maxY = WorldHeightAPI.getMaxY();
        for (int y = maxY - 1; y > 0; y--) {
            if (chunk.getBlockState(x & 15, y, z & 15).getMaterial().isSolid()) {
                return y + 1;
            }
        }
        return 64;
    }
}
