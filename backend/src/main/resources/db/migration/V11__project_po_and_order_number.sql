-- Release E: a PO number (typed, one per project) and an automatic order number like ORD/001/2026-27.
-- Only nullable columns and an index are added, so the previous version of the app keeps working on this schema.
ALTER TABLE project ADD COLUMN po_number    VARCHAR(60);
ALTER TABLE project ADD COLUMN order_number VARCHAR(30);
CREATE UNIQUE INDEX ux_project_order_number ON project (order_number);
