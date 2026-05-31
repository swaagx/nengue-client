package com.acpod.client.handler;



import com.acpod.client.NovaOverlay;

import com.acpod.client.gui.GuiHelper;

import com.acpod.client.module.Module;

import com.acpod.client.module.ModuleManager;

import com.acpod.client.module.impl.render.HudModule;

import com.acpod.client.module.impl.render.WallhackModule;

import com.acpod.client.module.impl.render.XrayModule;

import com.acpod.client.util.ClientEnv;

import com.acpod.client.util.CpsTracker;

import com.acpod.client.util.OreUtil;

import com.acpod.client.util.RenderUtil;

import net.minecraft.block.Block;

import net.minecraft.block.state.IBlockState;

import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.GlStateManager;

import net.minecraft.client.renderer.entity.RenderManager;

import net.minecraft.entity.player.EntityPlayer;

import net.minecraft.init.Blocks;

import net.minecraft.util.AxisAlignedBB;

import net.minecraft.util.BlockPos;

import net.minecraftforge.client.event.RenderGameOverlayEvent;

import net.minecraftforge.client.event.RenderWorldLastEvent;

import net.minecraftforge.fml.common.eventhandler.EventPriority;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;



import java.util.ArrayList;

import java.util.List;



public class RenderHandler {



    @SubscribeEvent(priority = EventPriority.NORMAL)

    public void onHud(RenderGameOverlayEvent.Post event) {

        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {

            return;

        }



        Minecraft mc = Minecraft.getMinecraft();

        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) {

            return;

        }



        HudModule hud = (HudModule) ModuleManager.getByName("HUD");

        if (hud == null || !hud.enabled || !hud.showOverlay.get()) {

            return;

        }



        CpsTracker.setWindowMs(hud.cpsWindow.getInt());



        float scale = hud.scale.getFloat();

        int x = hud.posX.getInt();

        int y = hud.posY.getInt();

        List<String> lines = new ArrayList<String>();



        if (hud.watermark.get()) {

            lines.add("v" + NovaOverlay.VERSION + "  |  " + ClientEnv.clientLabel());

        }

        if (hud.cpsLeft.get()) {

            lines.add(formatCps(hud, CpsTracker.getLeftCps(), "L"));

        }

        if (hud.cpsRight.get()) {

            lines.add(formatCps(hud, CpsTracker.getRightCps(), "R"));

        }

        if (hud.modules.get()) {

            for (Module module : ModuleManager.getModules()) {

                if (!module.enabled || module instanceof HudModule) {

                    continue;

                }

                lines.add(module.displayName);

            }

        }

        if (hud.coords.get()) {

            lines.add(String.format("%.0f / %.0f / %.0f",

                    mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ));

        }



        int padX = 6;

        int padY = 5;

        int lineHeight = 10;

        int headerHeight = 14;

        int width = Math.max(90, maxLineWidth(mc, NovaOverlay.NAME, lines) + padX * 2);

        int height = headerHeight + padY + Math.max(1, lines.size()) * lineHeight + padY;

        int alpha = (int) (hud.bgAlpha.get() * 255.0D) << 24;



        GlStateManager.pushMatrix();

        GlStateManager.scale(scale, scale, scale);



        GuiHelper.drawRect(x, y, x + width, y + height, alpha | 0x101218);

        GuiHelper.drawRect(x, y, x + width, y + 1, 0xFF4A7CFF);

        GuiHelper.drawRect(x, y + 1, x + width, y + headerHeight, 0x80202840);

        mc.fontRendererObj.drawStringWithShadow(NovaOverlay.NAME, x + padX, y + 3, 0xFFE8ECFF);



        int cy = y + headerHeight + padY;

        for (String line : lines) {

            int color = 0xFFBBBBBB;

            if (line.contains("CPS") || line.endsWith(" cps")) {

                color = 0xFF55D4FF;

            } else if (line.startsWith("v")) {

                color = 0xFF8A93B0;

            } else if (!line.contains("/")) {

                color = 0xFF7DFFAA;

            }

            mc.fontRendererObj.drawStringWithShadow(line, x + padX, cy, color);

            cy += lineHeight;

        }



        GlStateManager.popMatrix();

    }



    private String formatCps(HudModule hud, int cps, String side) {

        if (hud.cpsFormat.is("Label")) {

            return side + " CPS  " + cps;

        }

        return cps + " CPS";

    }



    private int maxLineWidth(Minecraft mc, String title, List<String> lines) {

        int max = mc.fontRendererObj.getStringWidth(title);

        for (String line : lines) {

            max = Math.max(max, mc.fontRendererObj.getStringWidth(line));

        }

        return max;

    }



    @SubscribeEvent

    public void onWorldRender(RenderWorldLastEvent event) {

        Minecraft mc = Minecraft.getMinecraft();

        if (mc.thePlayer == null || mc.theWorld == null) {

            return;

        }



        RenderManager rm = mc.getRenderManager();

        double px = rm.viewerPosX;

        double py = rm.viewerPosY;

        double pz = rm.viewerPosZ;



        WallhackModule wallhack = (WallhackModule) ModuleManager.getByName("Wallhack");

        if (wallhack != null && wallhack.enabled) {

            renderPlayers(mc, rm, px, py, pz, wallhack);

        }



        XrayModule xray = (XrayModule) ModuleManager.getByName("Xray");

        if (xray != null && xray.enabled) {

            renderOres(mc, px, py, pz, xray);

        }

    }



    private void renderPlayers(Minecraft mc, RenderManager rm, double px, double py, double pz, WallhackModule wallhack) {

        float lineA = wallhack.lineAlpha.getFloat();

        float fillA = wallhack.fillAlpha.getFloat();

        for (Object obj : mc.theWorld.playerEntities) {

            EntityPlayer player = (EntityPlayer) obj;

            if (player == mc.thePlayer || player.isDead) {

                continue;

            }

            if (mc.thePlayer.getDistanceToEntity(player) > wallhack.range.get()) {

                continue;

            }



            AxisAlignedBB bb = player.getEntityBoundingBox().offset(-px, -py, -pz);

            if (wallhack.outline.get()) {

                RenderUtil.drawOutlinedBox(bb, 0.35F, 0.75F, 1.0F, lineA);

            }

            if (wallhack.fill.get()) {

                RenderUtil.drawFilledBox(bb, 0.35F, 0.75F, 1.0F, fillA);

            }

        }

    }



    private void renderOres(Minecraft mc, double px, double py, double pz, XrayModule xray) {

        BlockPos center = new BlockPos(mc.thePlayer);

        int r = xray.range.getInt();

        int max = xray.maxBlocks.getInt();

        int count = 0;



        for (int x = -r; x <= r; x++) {

            for (int y = -r; y <= r; y++) {

                for (int z = -r; z <= r; z++) {

                    if (count >= max) {

                        return;

                    }

                    BlockPos pos = center.add(x, y, z);

                    IBlockState state = mc.theWorld.getBlockState(pos);

                    Block block = state.getBlock();

                    if (!isOreEnabled(block, xray)) {

                        continue;

                    }

                    count++;

                    float[] color = OreUtil.colorFor(block);

                    AxisAlignedBB bb = new AxisAlignedBB(

                            pos.getX() - px,

                            pos.getY() - py,

                            pos.getZ() - pz,

                            pos.getX() + 1 - px,

                            pos.getY() + 1 - py,

                            pos.getZ() + 1 - pz

                    );

                    RenderUtil.drawFilledBox(bb, color[0], color[1], color[2], color[3]);

                    RenderUtil.drawOutlinedBox(bb, color[0], color[1], color[2], 0.95F);

                }

            }

        }

    }



    private boolean isOreEnabled(Block block, XrayModule xray) {

        if (block == null || !OreUtil.isValuable(block)) {

            return false;

        }

        if (block == Blocks.diamond_ore || block == Blocks.emerald_ore) {

            return xray.diamonds.get();

        }

        if (block == Blocks.gold_ore) {

            return xray.gold.get();

        }

        if (block == Blocks.iron_ore) {

            return xray.iron.get();

        }

        if (block == Blocks.coal_ore) {

            return xray.coal.get();

        }

        return true;

    }

}

