-- Sample data: two repair companies (clients), each with its own customers, computers, parts and orders.
-- Orders 101-104 match the test scenarios in the Stage I design document.

-- Phase III tenant setting: FixIT Repairs requires a final inspection for every order, PC Doctor does not.
INSERT INTO organizations (id, name, final_inspection_required) VALUES
    (1, 'FixIT Repairs', 1),
    (2, 'PC Doctor',     0);

INSERT INTO customers (id, organization_id, name, phone) VALUES
    (1, 1, 'John Smith',   '+49 151 1111111'),
    (2, 2, 'Maria Garcia', '+49 151 2222222'),
    (3, 1, 'Lukas Weber',  '+49 151 3333333');

-- All demo users have the password "demo123" (stored only as a salted PBKDF2 hash).
INSERT INTO users (id, organization_id, name, role, customer_id, username, password_hash) VALUES
    (1, 1, 'Anna (employee, FixIT Repairs)',    'EMPLOYEE', NULL, 'anna',  'pbkdf2$120000$Fhi1quB3LwSR+rMpRZaBMQ==$s4iv8mxWzCkJtiwPmyxpB338MgclcKEpRXCb4qr3ecM='),
    (2, 2, 'Ben (employee, PC Doctor)',         'EMPLOYEE', NULL, 'ben',   'pbkdf2$120000$qP9SBubabtC/LfVKeqm0iw==$Ty5rXeWe5e7ENV8eyF6FGk7Q7Q1Eg4xdZwf/UAsuWi0='),
    (3, 1, 'John Smith (customer 1, FixIT Repairs)', 'CUSTOMER', 1, 'john',  'pbkdf2$120000$H6EKts3KTPRsgT3aLbOl1w==$WLW3ZtyvID15Q26FNXmb50ZwfYd8//Fz45xXV6abKQE='),
    (4, 2, 'Maria Garcia (customer 2, PC Doctor)',   'CUSTOMER', 2, 'maria', 'pbkdf2$120000$7x3LhbauV8Ci+Jo6Q2KqXw==$LFpiolwgVXzHdnMfqvpxE1Mq6ALs27Og+LrjEIcZ6TY='),
    (5, 1, 'Lukas Weber (customer 3, FixIT Repairs)', 'CUSTOMER', 3, 'lukas', 'pbkdf2$120000$fjeYYlwSaP94FMGGllLn5Q==$mWR0t9ZC2dtNyEVwaLnu+5YZV9w+aIOCPM3fLrT9bW4=');

INSERT INTO computers (id, organization_id, customer_id, model, ram_type, storage_interface) VALUES
    (1, 1, 1, 'Dell OptiPlex 7070',  'DDR4', 'SATA'),
    (2, 1, 1, 'Lenovo ThinkPad T14', 'DDR5', 'NVME'),
    (3, 1, 1, 'HP ProDesk 400',      'DDR4', 'SATA'),
    (4, 1, 1, 'Asus VivoBook 15',    'DDR4', 'NVME'),
    (5, 2, 2, 'Acer Aspire 5',       'DDR5', 'NVME'),
    (6, 1, 3, 'MSI Modern 14',       'DDR5', 'NVME'),
    (7, 1, 1, 'Lenovo IdeaPad 3',    'DDR4', 'NVME'),
    (8, 2, 2, 'HP Pavilion 15',      'DDR4', 'NVME');

INSERT INTO faults (id, name, required_part_category, final_inspection_required) VALUES
    (1, 'Faulty RAM module',                  'RAM',     1),
    (2, 'Failed SSD',                         'STORAGE', 1),
    (3, 'Overheating (dust, thermal paste)',  NULL,      0),
    (4, 'Operating system does not boot',     NULL,      0);

-- FixIT Repairs parts
INSERT INTO parts (id, organization_id, name, category, spec, stock) VALUES
    (1, 1, 'Kingston 8GB DDR4',          'RAM',     'DDR4', 2),
    (2, 1, 'Kingston 16GB DDR5',         'RAM',     'DDR5', 0),
    (3, 1, 'Samsung 870 EVO 500GB SATA', 'STORAGE', 'SATA', 3),
    (4, 1, 'Samsung 980 1TB NVMe',       'STORAGE', 'NVME', 1),
    (5, 1, 'Thermal paste',              'GENERAL', NULL,   10);

-- PC Doctor parts
INSERT INTO parts (id, organization_id, name, category, spec, stock) VALUES
    (6, 2, 'Crucial 16GB DDR5',  'RAM',     'DDR5', 4),
    (7, 2, 'WD Blue 1TB NVMe',   'STORAGE', 'NVME', 2);

INSERT INTO orders (id, organization_id, customer_id, computer_id, fault_id, part_id, status, final_inspection_passed, published_note) VALUES
    (101, 1, 1, 1, 1, NULL, 'AWAITING_REPAIR', NULL, 'Diagnosis: faulty RAM module. A replacement is planned.'),
    (102, 1, 1, 2, 1, NULL, 'AWAITING_REPAIR', NULL, NULL),
    (103, 1, 1, 3, 1, NULL, 'AWAITING_REPAIR', NULL, NULL),
    (104, 1, 1, 4, 3, NULL, 'UNDER_REPAIR',    NULL, NULL),
    (105, 1, 3, 6, 4, NULL, 'AWAITING_REPAIR', NULL, 'We are reinstalling the operating system.'),
    (201, 2, 2, 5, 2, NULL, 'AWAITING_REPAIR', NULL, 'Your SSD has failed and will be replaced.'),
    -- Phase III tenant-setting demo: two similar orders, all work done, no final inspection recorded,
    -- and a fault that does NOT require an inspection by itself.
    (106, 1, 1, 7, 4, NULL, 'UNDER_REPAIR',    NULL, NULL),
    (202, 2, 2, 8, 4, NULL, 'UNDER_REPAIR',    NULL, NULL);

INSERT INTO repair_work (order_id, description, done) VALUES
    (104, 'Clean fans and heatsink', 1),
    (104, 'Replace thermal paste',   0),
    (106, 'Reinstall the operating system', 1),
    (202, 'Reinstall the operating system', 1);
