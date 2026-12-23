-- V4: the demo match is now India vs Australia (the simulator uses real squad names).
-- We never edit V2 after it ran, so the change goes in a new migration.
UPDATE matches SET team_a = 'India', team_b = 'Australia' WHERE id = 'demo';
