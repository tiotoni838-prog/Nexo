CREATE TABLE `spec_items` (
	`id` int AUTO_INCREMENT NOT NULL,
	`stableKey` varchar(120) NOT NULL,
	`domain` varchar(120) NOT NULL,
	`topic` varchar(120) NOT NULL,
	`title` varchar(255) NOT NULL,
	`summary` text NOT NULL,
	`requirements` text NOT NULL,
	`dependencies` text NOT NULL,
	`acceptanceCriteria` text NOT NULL,
	`status` enum('pending','in_progress','blocked','completed') NOT NULL DEFAULT 'pending',
	`priority` enum('low','medium','high','critical') NOT NULL DEFAULT 'medium',
	`owner` varchar(120),
	`evidence` text,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `spec_items_id` PRIMARY KEY(`id`),
	CONSTRAINT `spec_items_stableKey_unique` UNIQUE(`stableKey`)
);
--> statement-breakpoint
CREATE TABLE `spec_links` (
	`id` int AUTO_INCREMENT NOT NULL,
	`itemId` int NOT NULL,
	`linkType` enum('task','code','test','evidence') NOT NULL,
	`label` varchar(255) NOT NULL,
	`url` text,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	CONSTRAINT `spec_links_id` PRIMARY KEY(`id`)
);
