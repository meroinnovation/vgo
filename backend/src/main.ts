import 'reflect-metadata';
import { ValidationPipe } from '@nestjs/common';
import { NestFactory } from '@nestjs/core';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import helmet from 'helmet';
import { AppModule } from './app.module';

async function bootstrap() {
  const app = await NestFactory.create(AppModule);
  app.use(helmet());
  app.enableCors({
    origin: process.env.CORS_ORIGIN ? process.env.CORS_ORIGIN.split(',') : true,
    credentials: true,
  });
  app.useGlobalPipes(new ValidationPipe({ transform: true, whitelist: true }));

  // Lightweight in-memory sliding window rate limit (120 req/min per IP)
  const hits = new Map<string, { count: number; resetAt: number }>();
  app.use((req: any, res: any, next: () => void) => {
    const ip = req.ip || 'unknown';
    const now = Date.now();
    const entry = hits.get(ip);
    if (!entry || entry.resetAt < now) {
      hits.set(ip, { count: 1, resetAt: now + 60_000 });
      return next();
    }
    entry.count += 1;
    if (entry.count > 120) {
      res.status(429).json({ statusCode: 429, message: 'Rate limit exceeded' });
      return;
    }
    next();
  });

  const swaggerConfig = new DocumentBuilder()
    .setTitle('VGO IPTV Enterprise API')
    .setDescription('Live TV, Individual M3U/M3U8, Bulk Playlist Sync, VOD, EPG, Subscriptions, and RBAC Admin API')
    .setVersion('1.0.0')
    .addBearerAuth()
    .build();
  const doc = SwaggerModule.createDocument(app, swaggerConfig);
  SwaggerModule.setup('api/docs', app, doc);

  const port = Number(process.env.PORT || 3001);
  await app.listen(port, '0.0.0.0');
  console.log(`VGO IPTV Backend listening on http://0.0.0.0:${port} (Swagger: /api/docs)`);
}

bootstrap();
