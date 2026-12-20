package com.naruto.generator;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.util.Random;

public class KamuiChunkGenerator extends ChunkGenerator {

    @Override
    public ChunkData generateChunkData(World world, Random random, int chunkX, int chunkZ, BiomeGrid biome) {
        ChunkData chunk = createChunkData(world);
        
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlock(x, 0, z, Material.BLACK_CONCRETE);
            }
        }
        
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int globalX = chunkX * 16 + x;
                int globalZ = chunkZ * 16 + z;
                
                int gridX = Math.floorDiv(globalX, 8);
                int gridZ = Math.floorDiv(globalZ, 8);
                
                Random gridRandom = new Random(world.getSeed() + gridX * 31337L + gridZ * 31L);
                
                if (gridRandom.nextDouble() < 0.6) {
                    int height = 10 + gridRandom.nextInt(40);
                    Material mat = gridRandom.nextBoolean() ? Material.CYAN_TERRACOTTA : Material.LIGHT_GRAY_CONCRETE;
                    
                    int subX = Math.floorDiv(globalX, 4);
                    int subZ = Math.floorDiv(globalZ, 4);
                    Random subRandom = new Random(world.getSeed() + subX * 73L + subZ * 13L);
                    
                    if (subRandom.nextDouble() < 0.3) {
                        height += 15;
                    }
                    
                    for (int y = 1; y <= height; y++) {
                        chunk.setBlock(x, y, z, mat);
                    }
                }
            }
        }
        
        return chunk;
    }
}
